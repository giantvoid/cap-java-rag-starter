package de.makarevych.caprag;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class PersistenceModelTest {

  @Autowired private PersistenceService db;

  @Test
  void storesDocumentChunkAndAuditLog() {
    String documentId = UUID.randomUUID().toString();
    Documents document = Documents.create();
    document.setId(documentId);
    document.setTitle("Synthetic IT Security Policy");
    document.setCategory("policy");
    document.setFileName("it-security.md");
    document.setMimeType("text/markdown");
    document.setStatus(IndexingStatus.NEW);
    document.setChunkCount(1);
    document.setRawContent("# Access control\nUse named accounts.");
    db.run(Insert.into(Documents_.class).entry(document));

    DocumentChunks chunk = DocumentChunks.create();
    chunk.setId(UUID.randomUUID().toString());
    chunk.setDocumentId(documentId);
    chunk.setChunkIndex(0);
    chunk.setSectionTitle("Access control");
    chunk.setContent("Use named accounts.");
    chunk.setTokenCount(3);
    db.run(Insert.into(DocumentChunks_.class).entry(chunk));

    QueryAuditLogs audit = QueryAuditLogs.create();
    audit.setId(UUID.randomUUID().toString());
    audit.setAskedAt(Instant.parse("2026-12-29T12:00:00Z"));
    audit.setAskedBy("reader");
    audit.setQuestion("Which accounts are allowed?");
    audit.setAnswerPreview("No RAG answer in M1.");
    audit.setCitedDocumentIds("[\"" + documentId + "\"]");
    audit.setProviderName("none");
    audit.setModelName("none");
    audit.setLatencyMs(0);
    audit.setStatus("NO_CONTEXT");
    db.run(Insert.into(QueryAuditLogs_.class).entry(audit));

    Documents stored =
        db.run(Select.from(Documents_.class).byId(documentId)).single(Documents.class);
    assertEquals("Synthetic IT Security Policy", stored.getTitle());
    assertEquals(IndexingStatus.NEW, stored.getStatus());

    long chunks =
        db.run(Select.from(DocumentChunks_.class).where(c -> c.document_ID().eq(documentId)))
            .rowCount();
    assertEquals(1, chunks);

    boolean auditFound =
        db.run(Select.from(QueryAuditLogs_.class).where(a -> a.askedBy().eq("reader")))
            .listOf(QueryAuditLogs.class)
            .stream()
            .anyMatch(row -> "NO_CONTEXT".equals(row.getStatus()));
    assertTrue(auditFound);
  }
}
