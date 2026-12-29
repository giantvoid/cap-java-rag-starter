package de.makarevych.caprag.vector;

import cds.gen.sap.cap.rag.DocumentChunks;
import cds.gen.sap.cap.rag.DocumentChunks_;
import cds.gen.sap.cap.rag.Documents;
import cds.gen.sap.cap.rag.Documents_;
import cds.gen.sap.cap.rag.IndexingStatus;
import com.sap.cds.ql.Select;
import com.sap.cds.services.persistence.PersistenceService;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.sql.DataSource;

/**
 * PostgreSQL + pgvector store. Embeddings live in {@code rag_chunk_vectors};
 * citation metadata is read from the CAP chunk tables.
 */
public class PgVectorStore implements VectorStore {

  private final DataSource dataSource;
  private final PersistenceService db;

  public PgVectorStore(DataSource dataSource, PersistenceService db) {
    this.dataSource = dataSource;
    this.db = db;
  }

  public void initialize() {
    try (Connection connection = dataSource.getConnection();
        Statement statement = connection.createStatement()) {
      statement.execute("CREATE EXTENSION IF NOT EXISTS vector");
      statement.execute(
          """
          CREATE TABLE IF NOT EXISTS rag_chunk_vectors (
            chunk_id VARCHAR(36) PRIMARY KEY,
            document_id VARCHAR(36) NOT NULL,
            embedding vector NOT NULL
          )
          """);
      statement.execute(
          "CREATE INDEX IF NOT EXISTS rag_chunk_vectors_document_id ON rag_chunk_vectors (document_id)");
    } catch (SQLException e) {
      throw new IllegalStateException("Could not initialize pgvector store", e);
    }
  }

  @Override
  public void upsert(String chunkId, String documentId, float[] embedding) {
    String sql =
        """
        INSERT INTO rag_chunk_vectors (chunk_id, document_id, embedding)
        VALUES (?, ?, ?::vector)
        ON CONFLICT (chunk_id) DO UPDATE
          SET document_id = EXCLUDED.document_id, embedding = EXCLUDED.embedding
        """;
    try (Connection connection = dataSource.getConnection();
        PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setString(1, chunkId);
      statement.setString(2, documentId);
      statement.setString(3, EmbeddingCodec.toPgVector(embedding));
      statement.executeUpdate();
    } catch (SQLException e) {
      throw new IllegalStateException("Could not upsert pgvector embedding", e);
    }
  }

  @Override
  public void deleteByDocument(String documentId) {
    try (Connection connection = dataSource.getConnection();
        PreparedStatement statement =
            connection.prepareStatement("DELETE FROM rag_chunk_vectors WHERE document_id = ?")) {
      statement.setString(1, documentId);
      statement.executeUpdate();
    } catch (SQLException e) {
      throw new IllegalStateException("Could not delete pgvector embeddings", e);
    }
  }

  @Override
  public List<VectorHit> search(float[] query, int topK) {
    Map<String, DocumentChunks> chunks = chunksById();
    Map<String, String> titles = indexedTitles();
    String sql =
        """
        SELECT chunk_id, document_id, 1 - (embedding <=> ?::vector) AS score
        FROM rag_chunk_vectors
        ORDER BY embedding <=> ?::vector
        LIMIT ?
        """;
    List<VectorHit> hits = new ArrayList<>();
    try (Connection connection = dataSource.getConnection();
        PreparedStatement statement = connection.prepareStatement(sql)) {
      String encoded = EmbeddingCodec.toPgVector(query);
      statement.setString(1, encoded);
      statement.setString(2, encoded);
      statement.setInt(3, topK);
      try (ResultSet rows = statement.executeQuery()) {
        while (rows.next()) {
          String chunkId = rows.getString("chunk_id");
          DocumentChunks chunk = chunks.get(chunkId);
          String documentId = rows.getString("document_id");
          if (chunk == null || !titles.containsKey(documentId)) {
            continue;
          }
          hits.add(
              new VectorHit(
                  chunkId,
                  documentId,
                  titles.get(documentId),
                  chunk.getSectionTitle(),
                  chunk.getPageNumber(),
                  chunk.getContent(),
                  rows.getDouble("score")));
        }
      }
    } catch (SQLException e) {
      throw new IllegalStateException("pgvector search failed", e);
    }
    return hits;
  }

  private Map<String, DocumentChunks> chunksById() {
    Map<String, DocumentChunks> chunks = new HashMap<>();
    for (DocumentChunks chunk : db.run(Select.from(DocumentChunks_.class)).listOf(DocumentChunks.class)) {
      chunks.put(chunk.getId(), chunk);
    }
    return chunks;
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
