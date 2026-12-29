package de.makarevych.caprag.provider;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Deterministic chat stub. It answers only from the prompt sources and never
 * invents a policy that is not already in the retrieved excerpts.
 */
public class MockLlmProvider implements LlmProvider {

  private static final Set<String> STOPWORDS =
      Set.of(
          "a", "an", "the", "is", "are", "was", "were", "be", "to", "of", "in", "on", "for", "and",
          "or", "what", "who", "when", "where", "why", "how", "does", "do", "did", "may", "can",
          "with", "from", "that", "this", "these", "those", "there", "not", "enough", "context");

  @Override
  public String name() {
    return "mock";
  }

  @Override
  public String model() {
    return "mock-extractive";
  }

  @Override
  public String complete(String systemPrompt, String userPrompt) {
    List<String> excerpts = excerpts(userPrompt);
    if (excerpts.isEmpty()) {
      return "NO_CONTEXT";
    }
    Set<String> questionTokens = contentTokens(question(userPrompt));
    int bestIndex = -1;
    int bestOverlap = 0;
    for (int i = 0; i < excerpts.size(); i++) {
      int overlap = overlap(questionTokens, contentTokens(excerpts.get(i)));
      if (overlap > bestOverlap) {
        bestOverlap = overlap;
        bestIndex = i;
      }
    }
    if (bestIndex < 0 || bestOverlap == 0) {
      return "NO_CONTEXT";
    }
    return "Based on the retrieved sources: " + excerpts.get(bestIndex) + " [" + (bestIndex + 1) + "]";
  }

  static String question(String userPrompt) {
    if (userPrompt == null) {
      return "";
    }
    int start = userPrompt.indexOf("Question:");
    if (start < 0) {
      return "";
    }
    String rest = userPrompt.substring(start + "Question:".length());
    int sources = rest.indexOf("Sources:");
    return (sources < 0 ? rest : rest.substring(0, sources)).trim();
  }

  static List<String> excerpts(String userPrompt) {
    List<String> excerpts = new ArrayList<>();
    if (userPrompt == null) {
      return excerpts;
    }
    String marker = "Excerpt:";
    int from = 0;
    while (true) {
      int start = userPrompt.indexOf(marker, from);
      if (start < 0) {
        return excerpts;
      }
      String rest = userPrompt.substring(start + marker.length()).trim();
      int next = rest.indexOf("\n[");
      String excerpt = (next < 0 ? rest : rest.substring(0, next)).replace('\n', ' ').trim();
      if (!excerpt.isBlank()) {
        excerpts.add(excerpt);
      }
      from = start + marker.length();
    }
  }

  static String firstExcerpt(String userPrompt) {
    List<String> excerpts = excerpts(userPrompt);
    return excerpts.isEmpty() ? "" : excerpts.get(0);
  }

  private static int overlap(Set<String> left, Set<String> right) {
    int count = 0;
    for (String token : left) {
      if (right.contains(token)) {
        count++;
      }
    }
    return count;
  }

  private static Set<String> contentTokens(String text) {
    Set<String> tokens = new LinkedHashSet<>();
    if (text == null || text.isBlank()) {
      return tokens;
    }
    for (String token : text.toLowerCase(Locale.ROOT).split("[^a-z0-9]+")) {
      if (token.length() >= 3 && !STOPWORDS.contains(token)) {
        tokens.add(token);
      }
    }
    return tokens;
  }
}
