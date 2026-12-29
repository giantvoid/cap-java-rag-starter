package de.makarevych.caprag.provider;

import java.util.List;

/** Text embeddings behind a stable port. Chat and embeddings can use different providers. */
public interface EmbeddingProvider {

  String name();

  String model();

  float[] embed(String text);

  default List<float[]> embedAll(List<String> texts) {
    return texts.stream().map(this::embed).toList();
  }
}
