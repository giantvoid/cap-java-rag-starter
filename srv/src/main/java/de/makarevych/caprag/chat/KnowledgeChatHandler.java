package de.makarevych.caprag.chat;

import cds.gen.knowledgechatservice.AnswerResult;
import cds.gen.knowledgechatservice.AskContext;
import cds.gen.knowledgechatservice.Citation;
import cds.gen.knowledgechatservice.KnowledgeChatService_;
import com.sap.cds.services.handler.EventHandler;
import com.sap.cds.services.handler.annotations.On;
import com.sap.cds.services.handler.annotations.ServiceName;
import de.makarevych.caprag.rag.RagAnswer;
import de.makarevych.caprag.rag.RagService;
import de.makarevych.caprag.vector.VectorHit;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

/** Answers {@code ask} from indexed chunks and returns structured citations. */
@Component
@ServiceName(KnowledgeChatService_.CDS_NAME)
public class KnowledgeChatHandler implements EventHandler {

  private final RagService rag;

  public KnowledgeChatHandler(RagService rag) {
    this.rag = rag;
  }

  @On(event = AskContext.CDS_NAME)
  public void ask(AskContext context) {
    String askedBy = context.getUserInfo() == null ? "anonymous" : context.getUserInfo().getName();
    RagAnswer answer = rag.ask(context.getQuestion(), context.getTopK(), askedBy);
    AnswerResult result = AnswerResult.create();
    result.setAnswer(answer.answer());
    result.setHasSufficientContext(answer.hasSufficientContext());
    result.setCitations(toCitations(answer.citations()));
    result.setProvider(answer.provider());
    result.setModel(answer.model());
    result.setLatencyMs(answer.latencyMs());
    context.setResult(result);
  }

  private static List<Citation> toCitations(List<VectorHit> hits) {
    List<Citation> citations = new ArrayList<>();
    for (VectorHit hit : hits) {
      Citation citation = Citation.create();
      citation.setDocumentId(hit.documentId());
      citation.setTitle(hit.documentTitle());
      citation.setSectionTitle(hit.sectionTitle());
      citation.setPageNumber(hit.pageNumber());
      citation.setExcerpt(excerpt(hit.content()));
      citation.setScore(BigDecimal.valueOf(hit.score()).setScale(4, RoundingMode.HALF_UP));
      citations.add(citation);
    }
    return citations;
  }

  private static String excerpt(String content) {
    if (content == null) {
      return "";
    }
    return content.length() <= 400 ? content : content.substring(0, 400);
  }
}
