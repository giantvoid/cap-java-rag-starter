package de.makarevych.caprag.provider;

/** Chat completion behind a stable port. Implementations must not invent a provider name. */
public interface LlmProvider {

  String name();

  String model();

  String complete(String systemPrompt, String userPrompt);
}
