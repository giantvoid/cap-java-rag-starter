package de.makarevych.caprag.admin;

import cds.gen.knowledgeadminservice.Documents;
import cds.gen.knowledgeadminservice.DocumentsReindexContext;
import cds.gen.knowledgeadminservice.Documents_;
import cds.gen.knowledgeadminservice.KnowledgeAdminService_;
import com.sap.cds.ql.cqn.CqnAnalyzer;
import com.sap.cds.reflect.CdsModel;
import com.sap.cds.services.cds.CdsCreateEventContext;
import com.sap.cds.services.cds.CdsUpdateEventContext;
import com.sap.cds.services.cds.CqnService;
import com.sap.cds.services.handler.EventHandler;
import com.sap.cds.services.handler.annotations.After;
import com.sap.cds.services.handler.annotations.On;
import com.sap.cds.services.handler.annotations.ServiceName;
import de.makarevych.caprag.ingestion.IngestionService;
import java.util.List;
import org.springframework.stereotype.Component;

/** Uploads become chunks after the active document is created or updated. */
@Component
@ServiceName(KnowledgeAdminService_.CDS_NAME)
public class KnowledgeAdminHandler implements EventHandler {

  private final IngestionService ingestion;
  private final CdsModel model;

  public KnowledgeAdminHandler(IngestionService ingestion, CdsModel model) {
    this.ingestion = ingestion;
    this.model = model;
  }

  @After(event = CqnService.EVENT_CREATE, entity = Documents_.CDS_NAME)
  public void afterCreate(CdsCreateEventContext context, List<Documents> documents) {
    documents.forEach(document -> ingestIfActive(document.getId(), document.getIsActiveEntity()));
  }

  @After(event = CqnService.EVENT_UPDATE, entity = Documents_.CDS_NAME)
  public void afterUpdate(CdsUpdateEventContext context, List<Documents> documents) {
    documents.forEach(document -> ingestIfActive(document.getId(), document.getIsActiveEntity()));
  }

  @On(event = DocumentsReindexContext.CDS_NAME, entity = Documents_.CDS_NAME)
  public void reindex(DocumentsReindexContext context) {
    String id =
        CqnAnalyzer.create(model).analyze(context.getCqn()).targetKeys().get("ID").toString();
    cds.gen.sap.cap.rag.Documents stored = ingestion.ingest(id);
    Documents result = Documents.create();
    result.setId(stored.getId());
    result.setTitle(stored.getTitle());
    result.setFileName(stored.getFileName());
    result.setMimeType(stored.getMimeType());
    result.setContentHash(stored.getContentHash());
    result.setStatus(stored.getStatus());
    result.setErrorMessage(stored.getErrorMessage());
    result.setChunkCount(stored.getChunkCount());
    result.setIsActiveEntity(true);
    context.setResult(result);
  }

  private void ingestIfActive(String id, Boolean active) {
    if (id != null && !Boolean.FALSE.equals(active)) {
      ingestion.ingest(id);
    }
  }
}
