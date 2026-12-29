package de.makarevych.caprag.rag;

import cds.gen.sap.cap.rag.QueryAuditLogs;
import cds.gen.sap.cap.rag.QueryAuditLogs_;
import com.sap.cds.ql.Insert;
import com.sap.cds.services.persistence.PersistenceService;
import de.makarevych.caprag.provider.EmbeddingProvider;
import de.makarevych.caprag.provider.LlmProvider;
import de.makarevych.caprag.vector.VectorHit;
import de.makarevych.caprag.vector.VectorStore;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;

/**
 * Retrieval-augmented answering with structured citations and an audit row.
 * Citations come from retrieved chunks, not from free-form model text.
 */
@Service
public class RagService {

  static final String NO_CONTEXT_ANSWER =
      "No supporting documents were found for this question. The assistant does not answer without a source.";

  private final EmbeddingProvider embeddings;
  private final LlmProvider llm;
  private final VectorStore vectors;
  private final PromptBuilder prompts;
  private final RagProperties properties;
  private final PersistenceService db;

  public RagService(
      EmbeddingProvider embeddings,
      LlmProvider llm,
      VectorStore vectors,
      PromptBuilder prompts,
      RagProperties properties,
      PersistenceService db) {
    this.embeddings = embeddings;
    this.llm = llm;
    this.vectors = vectors;
    this.prompts = prompts;
    this.properties = properties;
    this.db = db;
  }

  public RagAnswer ask(String question, Integer topK, String askedBy) {
    long started = System.currentTimeMillis();
    String user = askedBy == null || askedBy.isBlank() ? "anonymous" : askedBy;
    String trimmed = question == null ? "" : question.trim();
    try {
      if (trimmed.isEmpty()) {
        return finish(trimmed, user, NO_CONTEXT_ANSWER, false, List.of(), started, "NO_CONTEXT");
      }
      int limit = resolveTopK(topK);
      float[] query = embeddings.embed(trimmed);
      List<VectorHit> hits =
          vectors.search(query, limit).stream()
              .filter(hit -> hit.score() >= properties.getRetrieval().getMinScore())
              .toList();
      if (hits.isEmpty()) {
        return finish(trimmed, user, NO_CONTEXT_ANSWER, false, List.of(), started, "NO_CONTEXT");
      }
      String answer = llm.complete(prompts.systemPrompt(), prompts.userPrompt(trimmed, hits));
      if (AnswerGrounding.declines(answer)) {
        return finish(trimmed, user, NO_CONTEXT_ANSWER, false, List.of(), started, "NO_CONTEXT");
      }
      List<VectorHit> citations = AnswerGrounding.usedCitations(answer, hits);
      if (citations.isEmpty()) {
        return finish(trimmed, user, NO_CONTEXT_ANSWER, false, List.of(), started, "NO_CONTEXT");
      }
      return finish(trimmed, user, answer, true, citations, started, "OK");
    } catch (RuntimeException ex) {
      String message = "The assistant could not complete this question from the document store.";
      return finish(trimmed, user, message, false, List.of(), started, "ERROR");
    }
  }

  private RagAnswer finish(
      String question,
      String askedBy,
      String answer,
      boolean hasContext,
      List<VectorHit> citations,
      long started,
      String status) {
    int latency = (int) Math.min(Integer.MAX_VALUE, System.currentTimeMillis() - started);
    writeAudit(question, askedBy, answer, citations, latency, status);
    return new RagAnswer(answer, hasContext, citations, llm.name(), llm.model(), latency, status);
  }

  private void writeAudit(
      String question,
      String askedBy,
      String answer,
      List<VectorHit> citations,
      int latencyMs,
      String status) {
    QueryAuditLogs row = QueryAuditLogs.create();
    row.setId(UUID.randomUUID().toString());
    row.setAskedAt(Instant.now());
    row.setAskedBy(askedBy);
    row.setQuestion(truncate(question, 2000));
    row.setAnswerPreview(truncate(answer, 1000));
    row.setCitedDocumentIds(citedIds(citations));
    row.setProviderName(llm.name());
    row.setModelName(llm.model());
    row.setLatencyMs(latencyMs);
    row.setStatus(status);
    db.run(Insert.into(QueryAuditLogs_.class).entry(row));
  }

  private int resolveTopK(Integer topK) {
    int value = topK == null || topK < 1 ? properties.getRetrieval().getDefaultTopK() : topK;
    return Math.min(value, properties.getRetrieval().getMaxTopK());
  }

  private static String citedIds(List<VectorHit> citations) {
    Set<String> ids = new LinkedHashSet<>();
    for (VectorHit hit : citations) {
      ids.add(hit.documentId());
    }
    List<String> quoted = new ArrayList<>();
    for (String id : ids) {
      quoted.add("\"" + id + "\"");
    }
    return "[" + String.join(",", quoted) + "]";
  }

  private static String truncate(String value, int max) {
    if (value == null) {
      return "";
    }
    return value.length() <= max ? value : value.substring(0, max);
  }
}
