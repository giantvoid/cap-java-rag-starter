package de.makarevych.caprag.provider;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class HttpProviderTest {

  private HttpServer server;
  private String baseUrl;
  private final AtomicReference<String> lastAuth = new AtomicReference<>();
  private final AtomicReference<String> lastPath = new AtomicReference<>();

  @BeforeEach
  void startServer() throws IOException {
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext(
        "/",
        exchange -> {
          lastAuth.set(exchange.getRequestHeaders().getFirst("Authorization"));
          lastPath.set(exchange.getRequestURI().getPath());
          String body =
              switch (exchange.getRequestURI().getPath()) {
                case "/api/chat" -> "{\"message\":{\"content\":\"cited answer\"}}";
                case "/api/embed" -> "{\"embeddings\":[[0.25,0.75]]}";
                case "/v1/chat/completions" ->
                    "{\"choices\":[{\"message\":{\"content\":\"openai answer\"}}]}";
                case "/v1/embeddings" -> "{\"data\":[{\"embedding\":[0.1,0.2,0.3]}]}";
                default -> "{}";
              };
          byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
          exchange.getResponseHeaders().add("Content-Type", "application/json");
          exchange.sendResponseHeaders(200, bytes.length);
          try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
          }
        });
    server.start();
    baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
  }

  @AfterEach
  void stopServer() {
    server.stop(0);
  }

  @Test
  void ollamaChatAndEmbedStayOnTheNativeApi() {
    OllamaClient client = new OllamaClient(new HttpJsonClient(), baseUrl, "");
    assertEquals("cited answer", client.chat("llama3.2", "system", "question"));
    assertEquals("/api/chat", lastPath.get());
    float[] embedding = client.embed("nomic-embed-text", "travel");
    assertEquals("/api/embed", lastPath.get());
    assertEquals(2, embedding.length);
    assertEquals(0.25f, embedding[0]);
  }

  @Test
  void ollamaCloudSendsBearerKey() {
    OllamaClient client = new OllamaClient(new HttpJsonClient(), baseUrl, "local-bearer");
    client.chat("gemma4:31b", "system", "question");
    assertEquals("Bearer local-bearer", lastAuth.get());
  }

  @Test
  void openAiCompatibleUsesConfiguredBaseUrl() {
    OpenAiCompatibleClient client = new OpenAiCompatibleClient(new HttpJsonClient(), baseUrl + "/v1", "");
    assertEquals("openai answer", client.chat("local-model", "system", "question"));
    float[] embedding = client.embed("local-embed", "travel");
    assertEquals(3, embedding.length);
    assertTrue(lastPath.get().startsWith("/v1/"));
  }
}
