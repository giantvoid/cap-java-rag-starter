package de.makarevych.caprag.admin;

import cds.gen.knowledgeadminservice.DocumentsReindexContext;
import cds.gen.knowledgeadminservice.KnowledgeAdminService_;
import com.sap.cds.services.ErrorStatuses;
import com.sap.cds.services.ServiceException;
import com.sap.cds.services.handler.EventHandler;
import com.sap.cds.services.handler.annotations.On;
import com.sap.cds.services.handler.annotations.ServiceName;
import org.springframework.stereotype.Component;

/**
 * Admin service handlers. Ingestion and reindexing are milestone M2.
 */
@Component
@ServiceName(KnowledgeAdminService_.CDS_NAME)
public class KnowledgeAdminHandler implements EventHandler {

  @On(event = DocumentsReindexContext.CDS_NAME)
  public void reindex(DocumentsReindexContext context) {
    throw new ServiceException(
        ErrorStatuses.NOT_IMPLEMENTED,
        "Document reindexing is not available yet (milestone M2).");
  }
}
