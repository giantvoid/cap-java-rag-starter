package de.makarevych.caprag.provider;

/** Adapter that binds an embedding client to a provider name and model. */
public class NamedEmbeddingProvider implements EmbeddingProvider {

  private final String name;
  private final String model;
  private final EmbedCall call;

  public NamedEmbeddingProvider(String name, String model, EmbedCall call) {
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
  public float[] embed(String text) {
    return call.embed(model, text);
  }

  @FunctionalInterface
  public interface EmbedCall {
    float[] embed(String model, String text);
  }
}
