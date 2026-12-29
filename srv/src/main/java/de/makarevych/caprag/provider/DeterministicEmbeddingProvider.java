package de.makarevych.caprag.provider;

import java.util.Locale;

/**
 * Deterministic bag-of-words embedding for tests and the no-key local start.
 * Shared tokens land in the same dimensions, so cosine search stays predictable.
 */
public class DeterministicEmbeddingProvider implements EmbeddingProvider {

  static final int DIMENSIONS = 64;

  @Override
  public String name() {
    return "mock";
  }

  @Override
  public String model() {
    return "deterministic-hash-64";
  }

  @Override
  public float[] embed(String text) {
    float[] vector = new float[DIMENSIONS];
    if (text == null || text.isBlank()) {
      return vector;
    }
    for (String token : text.toLowerCase(Locale.ROOT).split("[^a-z0-9]+")) {
      if (token.isBlank()) {
        continue;
      }
      int hash = token.hashCode();
      vector[Math.floorMod(hash, DIMENSIONS)] += 1.0f;
      vector[Math.floorMod(hash / DIMENSIONS, DIMENSIONS)] += 0.5f;
    }
    return normalize(vector);
  }

  static float[] normalize(float[] vector) {
    double sum = 0;
    for (float value : vector) {
      sum += value * value;
    }
    if (sum == 0) {
      return vector;
    }
    float norm = (float) Math.sqrt(sum);
    float[] copy = new float[vector.length];
    for (int i = 0; i < vector.length; i++) {
      copy[i] = vector[i] / norm;
    }
    return copy;
  }
}
