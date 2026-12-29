package de.makarevych.caprag;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cds.gen.sap.cap.rag.DocumentChunks;
import cds.gen.sap.cap.rag.DocumentChunks_;
import cds.gen.sap.cap.rag.Documents;
import cds.gen.sap.cap.rag.Documents_;
import cds.gen.sap.cap.rag.IndexingStatus;
import cds.gen.sap.cap.rag.QueryAuditLogs;
import cds.gen.sap.cap.rag.QueryAuditLogs_;
import com.sap.cds.ql.Insert;
import com.sap.cds.ql.Select;
import com.sap.cds.services.persistence.PersistenceService;
import de.makarevych.caprag.ingestion.IngestionService;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import org.springframework.core.io.ClassPathResource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class RagIntegrationTest {

  @Autowired private PersistenceService db;
  @Autowired private IngestionService ingestion;
  @Autowired private MockMvc mockMvc;

  @Test
  void indexedDocumentAnswersWithCitationsAndAudit() throws Exception {
    String id = ingestUniquePolicy();

    List<DocumentChunks> chunks =
        db.run(Select.from(DocumentChunks_.class).where(c -> c.document_ID().eq(id)))
            .listOf(DocumentChunks.class);
    assertFalse(chunks.isEmpty());
    assertTrue(chunks.get(0).getEmbeddingJson() != null && !chunks.get(0).getEmbeddingJson().isBlank());

    mockMvc
        .perform(
            post("/api/chat/ask")
                .with(httpBasic("reader", ""))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"question\":\"How many credits may Quokka field staff ZX9 claim?\",\"topK\":3}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.hasSufficientContext").value(true))
        .andExpect(jsonPath("$.provider").value("mock"))
        .andExpect(jsonPath("$.citations[0].documentId").value(id))
        .andExpect(jsonPath("$.citations[0].title").value("Synthetic Quokka Policy"))
        .andExpect(jsonPath("$.citations[0].sectionTitle").value("Quokka reimbursement ZX9"))
        .andExpect(jsonPath("$.citations[0].excerpt").isString())
        .andExpect(jsonPath("$.citations[0].score").isNumber())
        .andExpect(jsonPath("$.answer").isString());

    boolean audited =
        db.run(Select.from(QueryAuditLogs_.class).where(a -> a.askedBy().eq("reader")))
            .listOf(QueryAuditLogs.class)
            .stream()
            .anyMatch(
                row ->
                    "OK".equals(row.getStatus())
                        && row.getCitedDocumentIds() != null
                        && row.getCitedDocumentIds().contains(id));
    assertTrue(audited);
  }

  @Test
  void unrelatedQuestionFallsBackWithoutInventingSources() throws Exception {
    ingestTravelPolicy();

    mockMvc
        .perform(
            post("/api/chat/ask")
                .with(httpBasic("reader", ""))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"question\":\"zzzz qqqq plugh xyzzy\",\"topK\":3}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.hasSufficientContext").value(false))
        .andExpect(jsonPath("$.citations").isEmpty())
        .andExpect(jsonPath("$.answer").value(org.hamcrest.Matchers.containsString("No supporting documents")));

    boolean audited =
        db.run(Select.from(QueryAuditLogs_.class))
            .listOf(QueryAuditLogs.class)
            .stream()
            .anyMatch(row -> "NO_CONTEXT".equals(row.getStatus()));
    assertTrue(audited);
  }

  @Test
  void offTopicQuestionIsNoContextEvenWhenRetrievalReturnsHits() throws Exception {
    ingestSampleDocuments();

    for (String question :
        List.of("What is the capital of France?", "Who won the football world cup in 2014?")) {
      mockMvc
          .perform(
              post("/api/chat/ask")
                  .with(httpBasic("reader", ""))
                  .contentType(MediaType.APPLICATION_JSON)
                  .content("{\"question\":\"" + question + "\",\"topK\":3}"))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.hasSufficientContext").value(false))
          .andExpect(jsonPath("$.citations").isEmpty())
          .andExpect(
              jsonPath("$.answer").value(org.hamcrest.Matchers.containsString("No supporting documents")));

      boolean audited =
          db.run(Select.from(QueryAuditLogs_.class).where(a -> a.question().eq(question)))
              .listOf(QueryAuditLogs.class)
              .stream()
              .anyMatch(
                  row ->
                      "NO_CONTEXT".equals(row.getStatus())
                          && (row.getCitedDocumentIds() == null
                              || "[]".equals(row.getCitedDocumentIds())));
      assertTrue(audited);
    }
  }

  private String ingestTravelPolicy() {
    return ingest(
        "Synthetic Travel Policy",
        "travel-policy.md",
        "# Travel approval\nTrips above 500 EUR need manager approval.");
  }

  private void ingestSampleDocuments() throws Exception {
    ingestSample("Synthetic Travel Policy", "travel-policy.md");
    ingestSample("Synthetic IT Security Policy", "it-security-policy.md");
    ingestSample("Synthetic Product Handbook", "product-handbook.md");
    ingestSample("Synthetic Procurement Policy", "procurement-policy.md");
  }

  private void ingestSample(String title, String fileName) throws Exception {
    String raw =
        new ClassPathResource("sample-data/" + fileName).getContentAsString(StandardCharsets.UTF_8);
    ingest(title, fileName, raw);
  }

  private String ingestUniquePolicy() {
    return ingest(
        "Synthetic Quokka Policy",
        "quokka-policy.md",
        "# Quokka reimbursement ZX9\nQuokka field staff ZX9 may claim 42 credits after a signed form.");
  }

  private String ingest(String title, String fileName, String rawContent) {
    String id = UUID.randomUUID().toString();
    Documents document = Documents.create();
    document.setId(id);
    document.setTitle(title);
    document.setFileName(fileName);
    document.setMimeType("text/markdown");
    document.setRawContent(rawContent);
    document.setStatus(IndexingStatus.NEW);
    document.setChunkCount(0);
    db.run(Insert.into(Documents_.class).entry(document));
    Documents indexed = ingestion.ingest(id);
    assertEquals(IndexingStatus.INDEXED, indexed.getStatus());
    return id;
  }
}
