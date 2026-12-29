package de.makarevych.caprag.rag;

import de.makarevych.caprag.vector.VectorHit;
import java.util.List;

/** Builds a citation-constrained prompt from retrieved chunks. */
public class PromptBuilder {

  public String systemPrompt() {
    return """
        You are an enterprise knowledge assistant.
        Answer only from the numbered sources in the user message.
        Cite every source you use as [1], [2].
        If the sources do not contain the answer, reply with exactly NO_CONTEXT and nothing else.
        Do not invent policies, limits, or document titles.
        """
        .trim();
  }

  public String userPrompt(String question, List<VectorHit> hits) {
    StringBuilder prompt = new StringBuilder();
    prompt.append("Question: ").append(question).append("\n\nSources:\n");
    int index = 1;
    for (VectorHit hit : hits) {
      prompt
          .append('[')
          .append(index++)
          .append("] Document: ")
          .append(nullToEmpty(hit.documentTitle()))
          .append(" | Section: ")
          .append(nullToEmpty(hit.sectionTitle()))
          .append(" | Page: ")
          .append(hit.pageNumber() == null ? "n/a" : hit.pageNumber())
          .append('\n')
          .append("Excerpt: ")
          .append(nullToEmpty(hit.content()))
          .append("\n\n");
    }
    return prompt.toString().trim();
  }

  private static String nullToEmpty(String value) {
    return value == null ? "" : value;
  }
}
