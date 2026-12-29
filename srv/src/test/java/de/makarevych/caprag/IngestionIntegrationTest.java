package de.makarevych.caprag;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cds.gen.sap.cap.rag.DocumentChunks;
import cds.gen.sap.cap.rag.DocumentChunks_;
import cds.gen.sap.cap.rag.Documents;
import cds.gen.sap.cap.rag.Documents_;
import cds.gen.sap.cap.rag.IndexingStatus;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sap.cds.ql.Insert;
import com.sap.cds.ql.Select;
import com.sap.cds.services.persistence.PersistenceService;
import de.makarevych.caprag.ingestion.IngestionService;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.UUID;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class IngestionIntegrationTest {

  @Autowired private PersistenceService db;

  @Autowired private IngestionService ingestion;

  @Autowired private MockMvc mockMvc;

  private final ObjectMapper json = new ObjectMapper();

  @Test
  void markdownDocumentIsChunkedAndIndexed() {
    String id = insertMarkdown();

    Documents indexed = ingestion.ingest(id);

    assertEquals(IndexingStatus.INDEXED, indexed.getStatus());
    assertEquals(64, indexed.getContentHash().length());
    assertTrue(indexed.getChunkCount() >= 1);

    List<DocumentChunks> chunks =
        db.run(Select.from(DocumentChunks_.class).where(c -> c.document_ID().eq(id)))
            .listOf(DocumentChunks.class);
    assertEquals(indexed.getChunkCount(), chunks.size());
    assertEquals("Travel approval", chunks.get(0).getSectionTitle());
  }

  @Test
  void unchangedHashSkipsRechunking() {
    String id = insertMarkdown();
    Documents first = ingestion.ingest(id);
    Documents second = ingestion.ingest(id);

    assertEquals(first.getContentHash(), second.getContentHash());
    assertEquals(first.getChunkCount(), second.getChunkCount());
    assertEquals(IndexingStatus.INDEXED, second.getStatus());
  }

  @Test
  void unsupportedTypeIsMarkedFailed() {
    String id = UUID.randomUUID().toString();
    Documents document = Documents.create();
    document.setId(id);
    document.setTitle("Unsupported");
    document.setFileName("sheet.xlsx");
    document.setMimeType("application/vnd.ms-excel");
    document.setRawContent("not a supported document");
    document.setStatus(IndexingStatus.NEW);
    db.run(Insert.into(Documents_.class).entry(document));

    Documents failed = ingestion.ingest(id);

    assertEquals(IndexingStatus.FAILED, failed.getStatus());
    assertTrue(failed.getErrorMessage().contains("Unsupported"));
    assertEquals(0, failed.getChunkCount());
  }

  @Test
  void pdfMediaUploadExtractsPageChunks() {
    String id = UUID.randomUUID().toString();
    Documents document = Documents.create();
    document.setId(id);
    document.setTitle("Synthetic Security Policy");
    document.setFileName("security.pdf");
    document.setMimeType("application/pdf");
    document.setContent(new ByteArrayInputStream(pdfWithText("Use named accounts.")));
    document.setStatus(IndexingStatus.NEW);
    document.setChunkCount(0);
    db.run(Insert.into(Documents_.class).entry(document));

    Documents indexed = ingestion.ingest(id);

    assertEquals(IndexingStatus.INDEXED, indexed.getStatus());
    assertTrue(indexed.getRawContent().contains("named accounts"));
    List<DocumentChunks> chunks =
        db.run(Select.from(DocumentChunks_.class).where(c -> c.document_ID().eq(id)))
            .listOf(DocumentChunks.class);
    assertEquals(1, chunks.size());
    assertEquals(1, chunks.get(0).getPageNumber());
    assertEquals("Page 1", chunks.get(0).getSectionTitle());
  }

  @Test
  void odataMarkdownUploadIsIndexed() throws Exception {
    String created =
        mockMvc
            .perform(
                post("/api/admin/Documents")
                    .with(httpBasic("admin", ""))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        """
                        {"title":"Synthetic Travel Policy","fileName":"travel-policy.md","mimeType":"text/markdown"}
                        """))
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getContentAsString();
    JsonNode draft = json.readTree(created);
    String id = draft.get("ID").asText();
    boolean active = draft.path("IsActiveEntity").asBoolean(true);

    mockMvc
        .perform(
            put("/api/admin/Documents(ID=" + id + ",IsActiveEntity=" + active + ")/content")
                .with(httpBasic("admin", ""))
                .contentType("text/markdown")
                .content("# Travel approval\nTrips above 500 EUR need manager approval."))
        .andExpect(status().is2xxSuccessful());

    if (!active) {
      mockMvc
          .perform(
              post("/api/admin/Documents(ID=" + id + ",IsActiveEntity=false)/KnowledgeAdminService.draftActivate")
                  .with(httpBasic("admin", ""))
                  .contentType(MediaType.APPLICATION_JSON)
                  .content("{}"))
          .andExpect(status().is2xxSuccessful());
    }

    Documents stored =
        db.run(Select.from(Documents_.class).byId(id)).single(Documents.class);
    assertEquals(IndexingStatus.INDEXED, stored.getStatus());
    assertTrue(stored.getChunkCount() >= 1);
  }

  @Test
  void adminReindexReturnsIndexedDocument() throws Exception {
    String id = insertMarkdown();

    mockMvc
        .perform(
            post("/api/admin/Documents(ID=" + id + ",IsActiveEntity=true)/KnowledgeAdminService.reindex")
                .with(httpBasic("admin", ""))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("INDEXED"))
        .andExpect(jsonPath("$.chunkCount").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)));
  }

  private String insertMarkdown() {
    String id = UUID.randomUUID().toString();
    Documents document = Documents.create();
    document.setId(id);
    document.setTitle("Synthetic Travel Policy");
    document.setFileName("travel-policy.md");
    document.setMimeType("text/markdown");
    document.setRawContent("# Travel approval\nTrips above 500 EUR need manager approval.");
    document.setStatus(IndexingStatus.NEW);
    document.setChunkCount(0);
    db.run(Insert.into(Documents_.class).entry(document));
    return id;
  }

  private static byte[] pdfWithText(String text) {
    try (PDDocument document = new PDDocument();
        ByteArrayOutputStream out = new ByteArrayOutputStream()) {
      PDPage page = new PDPage();
      document.addPage(page);
      try (PDPageContentStream stream = new PDPageContentStream(document, page)) {
        stream.beginText();
        stream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
        stream.newLineAtOffset(50, 700);
        stream.showText(text);
        stream.endText();
      }
      document.save(out);
      return out.toByteArray();
    } catch (Exception e) {
      throw new IllegalStateException("Could not build a synthetic PDF", e);
    }
  }
}
