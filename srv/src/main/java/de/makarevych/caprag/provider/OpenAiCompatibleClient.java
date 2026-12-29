package de.makarevych.caprag.provider;

import tools.jackson.databind.JsonNode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** OpenAI-compatible chat and embedding calls against a configurable base URL. */
public class OpenAiCompatibleClient {

  private final HttpJsonClient http;
  private final String baseUrl;
  private final String apiKey;

  public OpenAiCompatibleClient(HttpJsonClient http, String baseUrl, String apiKey) {
    this.http = http;
    this.baseUrl = trimSlash(baseUrl);
    this.apiKey = apiKey;
  }

  public String chat(String model, String systemPrompt, String userPrompt) {
    Map<String, Object> body = new LinkedHashMap<>();
    body.put("model", model);
    body.put(
        "messages",
        List.of(
            Map.of("role", "system", "content", systemPrompt),
            Map.of("role", "user", "content", userPrompt)));
    JsonNode response = http.post(baseUrl + "/chat/completions", headers(), body);
    String content = response.path("choices").path(0).path("message").path("content").asText("");
    if (content.isBlank()) {
      throw new ProviderException("OpenAI-compatible chat response did not contain a message");
    }
    return content;
  }

  public float[] embed(String model, String text) {
    JsonNode response =
        http.post(baseUrl + "/embeddings", headers(), Map.of("model", model, "input", text));
    JsonNode embedding = response.path("data").path(0).path("embedding");
    if (!embedding.isArray() || embedding.isEmpty()) {
      throw new ProviderException("OpenAI-compatible embed response did not contain an embedding");
    }
    return OllamaClient.toVector(embedding);
  }

  private Map<String, String> headers() {
    if (apiKey == null || apiKey.isBlank()) {
      return Map.of();
    }
    return Map.of("Authorization", "Bearer " + apiKey);
  }

  private static String trimSlash(String url) {
    if (url == null || url.isBlank()) {
      throw new ProviderException("OpenAI-compatible base URL is required");
    }
    return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
  }
}
