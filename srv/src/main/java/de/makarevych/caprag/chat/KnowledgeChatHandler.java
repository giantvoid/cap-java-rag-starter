package de.makarevych.caprag.chat;

import cds.gen.knowledgechatservice.AnswerResult;
import cds.gen.knowledgechatservice.AskContext;
import cds.gen.knowledgechatservice.KnowledgeChatService_;
import com.sap.cds.services.handler.EventHandler;
import com.sap.cds.services.handler.annotations.On;
import com.sap.cds.services.handler.annotations.ServiceName;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Chat service handlers. Retrieval and answer generation are milestone M3.
 * The stub keeps the OData contract stable and never invents document content.
 */
@Component
@ServiceName(KnowledgeChatService_.CDS_NAME)
public class KnowledgeChatHandler implements EventHandler {

  @On(event = AskContext.CDS_NAME)
  public void ask(AskContext context) {
    AnswerResult result = AnswerResult.create();
    result.setAnswer(
        "RAG answering is not available yet (milestone M3). No document context was used.");
    result.setHasSufficientContext(false);
    result.setCitations(List.of());
    result.setProvider("none");
    result.setModel("none");
    result.setLatencyMs(0);
    context.setResult(result);
  }
}
