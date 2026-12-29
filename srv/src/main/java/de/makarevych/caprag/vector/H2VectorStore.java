package de.makarevych.caprag.vector;

import cds.gen.sap.cap.rag.DocumentChunks;
import cds.gen.sap.cap.rag.DocumentChunks_;
import cds.gen.sap.cap.rag.Documents;
import cds.gen.sap.cap.rag.Documents_;
import cds.gen.sap.cap.rag.IndexingStatus;
import com.sap.cds.ql.Select;
import com.sap.cds.ql.Update;
import com.sap.cds.services.persistence.PersistenceService;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * In-process cosine search over {@code embeddingJson}. Used by the H2 profile
 * and by tests that must run without Docker.
 */
public class H2VectorStore implements VectorStore {

  private final PersistenceService db;

  public H2VectorStore(PersistenceService db) {
    this.db = db;
  }

  @Override
  public void upsert(String chunkId, String documentId, float[] embedding) {
    DocumentChunks patch = DocumentChunks.create();
    patch.setEmbeddingJson(EmbeddingCodec.toJson(embedding));
    db.run(Update.entity(DocumentChunks_.class).data(patch).byId(chunkId));
  }

  @Override
  public void deleteByDocument(String documentId) {
    // Chunk rows are deleted by ingestion; embeddings live on those rows.
  }

  @Override
  public List<VectorHit> search(float[] query, int topK) {
    Map<String, String> titles = indexedTitles();
    List<VectorHit> hits = new ArrayList<>();
    for (DocumentChunks chunk : db.run(Select.from(DocumentChunks_.class)).listOf(DocumentChunks.class)) {
      if (!titles.containsKey(chunk.getDocumentId())) {
        continue;
      }
      float[] embedding = EmbeddingCodec.fromJson(chunk.getEmbeddingJson());
      if (embedding.length == 0) {
        continue;
      }
      hits.add(
          new VectorHit(
              chunk.getId(),
              chunk.getDocumentId(),
              titles.get(chunk.getDocumentId()),
              chunk.getSectionTitle(),
              chunk.getPageNumber(),
              chunk.getContent(),
              CosineSimilarity.score(query, embedding)));
    }
    hits.sort(Comparator.comparingDouble(VectorHit::score).reversed());
    if (hits.size() > topK) {
      return List.copyOf(hits.subList(0, topK));
    }
    return List.copyOf(hits);
  }

  private Map<String, String> indexedTitles() {
    Map<String, String> titles = new HashMap<>();
    for (Documents document : db.run(Select.from(Documents_.class)).listOf(Documents.class)) {
      if (IndexingStatus.INDEXED.equals(document.getStatus())) {
        titles.put(document.getId(), document.getTitle());
      }
    }
    return titles;
  }
}
