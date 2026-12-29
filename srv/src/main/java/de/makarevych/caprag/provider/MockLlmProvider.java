package de.makarevych.caprag.provider;

/**
 * Deterministic chat stub. It answers only from the prompt sources and never
 * invents a policy that is not already in the retrieved excerpts.
 */
public class MockLlmProvider implements LlmProvider {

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
    String excerpt = firstExcerpt(userPrompt);
    if (excerpt.isBlank()) {
      return "No supporting documents were found for this question.";
    }
    return "Based on the retrieved sources: " + excerpt;
  }

  static String firstExcerpt(String userPrompt) {
    if (userPrompt == null) {
      return "";
    }
    String marker = "Excerpt:";
    int start = userPrompt.indexOf(marker);
    if (start < 0) {
      return "";
    }
    String rest = userPrompt.substring(start + marker.length()).trim();
    int next = rest.indexOf("\n[");
    String excerpt = next < 0 ? rest : rest.substring(0, next);
    return excerpt.replace('\n', ' ').trim();
  }
}
