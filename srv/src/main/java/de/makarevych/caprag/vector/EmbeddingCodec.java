package de.makarevych.caprag.vector;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

/** Serializes embedding vectors as a JSON array of numbers. */
public final class EmbeddingCodec {

  private static final ObjectMapper JSON = new ObjectMapper();

  private EmbeddingCodec() {}

  public static String toJson(float[] vector) {
    try {
      return JSON.writeValueAsString(vector);
    } catch (JacksonException e) {
      throw new IllegalStateException("Could not serialize embedding", e);
    }
  }

  public static float[] fromJson(String json) {
    if (json == null || json.isBlank()) {
      return new float[0];
    }
    try {
      return JSON.readValue(json, float[].class);
    } catch (JacksonException e) {
      throw new IllegalStateException("Could not parse embedding", e);
    }
  }

  public static String toPgVector(float[] vector) {
    StringBuilder text = new StringBuilder("[");
    for (int i = 0; i < vector.length; i++) {
      if (i > 0) {
        text.append(',');
      }
      text.append(vector[i]);
    }
    return text.append(']').toString();
  }
}
