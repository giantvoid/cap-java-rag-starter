package de.makarevych.caprag;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cds.gen.sap.cap.rag.Documents;
import cds.gen.sap.cap.rag.Documents_;
import cds.gen.sap.cap.rag.IndexingStatus;
import com.sap.cds.ql.Insert;
import com.sap.cds.services.persistence.PersistenceService;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class KnowledgeServiceAuthorizationTest {

  @Autowired private MockMvc mockMvc;

  @Autowired private PersistenceService db;

  @Test
  void adminCanReadDocuments() throws Exception {
    mockMvc
        .perform(get("/api/admin/Documents").with(httpBasic("admin", "")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.value").isArray());
  }

  @Test
  void readerCannotAccessAdminService() throws Exception {
    mockMvc
        .perform(get("/api/admin/Documents").with(httpBasic("reader", "")))
        .andExpect(status().isForbidden());
  }

  @Test
  void anonymousCannotAccessAdminService() throws Exception {
    mockMvc.perform(get("/api/admin/Documents")).andExpect(status().isUnauthorized());
  }

  @Test
  void readerCanCallAsk() throws Exception {
    mockMvc
        .perform(
            post("/api/chat/ask")
                .with(httpBasic("reader", ""))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"question\":\"What is the travel approval limit?\",\"topK\":3}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.hasSufficientContext").value(false))
        .andExpect(jsonPath("$.citations").isArray())
        .andExpect(jsonPath("$.provider").value("none"));
  }

  @Test
  void adminCanCallAsk() throws Exception {
    mockMvc
        .perform(
            post("/api/chat/ask")
                .with(httpBasic("admin", ""))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"question\":\"Who approves travel?\",\"topK\":1}"))
        .andExpect(status().isOk());
  }

  @Test
  void anonymousCannotCallAsk() throws Exception {
    mockMvc
        .perform(
            post("/api/chat/ask")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"question\":\"What is the travel approval limit?\",\"topK\":3}"))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void readerCannotReindex() throws Exception {
    String id = insertDocument();
    mockMvc
        .perform(
            post("/api/admin/Documents(ID=" + id + ",IsActiveEntity=true)/KnowledgeAdminService.reindex")
                .with(httpBasic("reader", ""))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
        .andExpect(status().isForbidden());
  }

  @Test
  void adminCanReindex() throws Exception {
    String id = insertDocument();
    mockMvc
        .perform(
            post("/api/admin/Documents(ID=" + id + ",IsActiveEntity=true)/KnowledgeAdminService.reindex")
                .with(httpBasic("admin", ""))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("INDEXED"));
  }

  private String insertDocument() {
    String id = UUID.randomUUID().toString();
    Documents document = Documents.create();
    document.setId(id);
    document.setTitle("Synthetic Travel Policy");
    document.setFileName("travel-policy.md");
    document.setMimeType("text/markdown");
    document.setStatus(IndexingStatus.NEW);
    document.setChunkCount(0);
    document.setRawContent("# Travel approval\nTrips above 500 EUR need manager approval.");
    db.run(Insert.into(Documents_.class).entry(document));
    return id;
  }
}
