package de.makarevych.caprag.provider;

import tools.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Native Ollama chat and embedding calls. Cloud requests add a bearer key. */
public class OllamaClient {

  private final HttpJsonClient http;
  private final String baseUrl;
  private final String apiKey;

  public OllamaClient(HttpJsonClient http, String baseUrl, String apiKey) {
    this.http = http;
    this.baseUrl = trimSlash(baseUrl);
    this.apiKey = apiKey;
  }

  public String chat(String model, String systemPrompt, String userPrompt) {
    Map<String, Object> body = new LinkedHashMap<>();
    body.put("model", model);
    body.put("stream", false);
    body.put(
        "messages",
        List.of(
            Map.of("role", "system", "content", systemPrompt),
            Map.of("role", "user", "content", userPrompt)));
    JsonNode response = http.post(baseUrl + "/api/chat", headers(), body);
    String content = response.path("message").path("content").asText("");
    if (content.isBlank()) {
      throw new ProviderException("Ollama chat response did not contain a message");
    }
    return content;
  }

  public float[] embed(String model, String text) {
    JsonNode response =
        http.post(baseUrl + "/api/embed", headers(), Map.of("model", model, "input", text));
    JsonNode embeddings = response.path("embeddings");
    if (!embeddings.isArray() || embeddings.isEmpty()) {
      throw new ProviderException("Ollama embed response did not contain embeddings");
    }
    return toVector(embeddings.get(0));
  }

  private Map<String, String> headers() {
    if (apiKey == null || apiKey.isBlank()) {
      return Map.of();
    }
    return Map.of("Authorization", "Bearer " + apiKey);
  }

  static float[] toVector(JsonNode array) {
    List<Float> values = new ArrayList<>();
    array.forEach(node -> values.add((float) node.asDouble()));
    float[] vector = new float[values.size()];
    for (int i = 0; i < values.size(); i++) {
      vector[i] = values.get(i);
    }
    return vector;
  }

  private static String trimSlash(String url) {
    if (url == null || url.isBlank()) {
      throw new ProviderException("Ollama base URL is required");
    }
    return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
  }
}
