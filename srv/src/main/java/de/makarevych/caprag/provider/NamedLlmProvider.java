package de.makarevych.caprag.provider;

/** Adapter that binds a chat client to a provider name and model. */
public class NamedLlmProvider implements LlmProvider {

  private final String name;
  private final String model;
  private final ChatCall call;

  public NamedLlmProvider(String name, String model, ChatCall call) {
    this.name = name;
    this.model = model;
    this.call = call;
  }

  @Override
  public String name() {
    return name;
  }

  @Override
  public String model() {
    return model;
  }

  @Override
  public String complete(String systemPrompt, String userPrompt) {
    return call.complete(model, systemPrompt, userPrompt);
  }

  @FunctionalInterface
  public interface ChatCall {
    String complete(String model, String systemPrompt, String userPrompt);
  }
}
