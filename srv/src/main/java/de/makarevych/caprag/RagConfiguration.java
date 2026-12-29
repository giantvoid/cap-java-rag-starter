package de.makarevych.caprag;

import com.sap.cds.services.persistence.PersistenceService;
import de.makarevych.caprag.provider.DeterministicEmbeddingProvider;
import de.makarevych.caprag.provider.EmbeddingProvider;
import de.makarevych.caprag.provider.HttpJsonClient;
import de.makarevych.caprag.provider.LlmProvider;
import de.makarevych.caprag.provider.MockLlmProvider;
import de.makarevych.caprag.provider.NamedEmbeddingProvider;
import de.makarevych.caprag.provider.NamedLlmProvider;
import de.makarevych.caprag.provider.OllamaClient;
import de.makarevych.caprag.provider.OpenAiCompatibleClient;
import de.makarevych.caprag.provider.ProviderException;
import de.makarevych.caprag.rag.PromptBuilder;
import de.makarevych.caprag.rag.RagProperties;
import de.makarevych.caprag.vector.H2VectorStore;
import de.makarevych.caprag.vector.PgVectorStore;
import de.makarevych.caprag.vector.VectorStore;
import javax.sql.DataSource;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(RagProperties.class)
public class RagConfiguration {

  @Bean
  HttpJsonClient httpJsonClient() {
    return new HttpJsonClient();
  }

  @Bean
  PromptBuilder promptBuilder() {
    return new PromptBuilder();
  }

  @Bean
  LlmProvider llmProvider(RagProperties properties, HttpJsonClient http) {
    String provider = normalize(properties.getLlm().getProvider());
    return switch (provider) {
      case "mock" -> new MockLlmProvider();
      case "ollama" -> {
        OllamaClient client =
            new OllamaClient(http, properties.getOllama().getBaseUrl(), properties.getOllama().getApiKey());
        yield new NamedLlmProvider("ollama", properties.getOllama().getChatModel(), client::chat);
      }
      case "ollama-cloud" -> {
        OllamaClient client =
            new OllamaClient(
                http, properties.getOllamaCloud().getBaseUrl(), properties.getOllamaCloud().getApiKey());
        yield new NamedLlmProvider(
            "ollama-cloud",
            properties.getOllamaCloud().getChatModel(),
            (model, system, user) -> {
              requireKey(properties.getOllamaCloud().getApiKey(), "OLLAMA_API_KEY");
              return client.chat(model, system, user);
            });
      }
      case "openai-compatible" -> {
        OpenAiCompatibleClient client =
            new OpenAiCompatibleClient(
                http,
                properties.getOpenaiCompatible().getBaseUrl(),
                properties.getOpenaiCompatible().getApiKey());
        yield new NamedLlmProvider(
            "openai-compatible", properties.getOpenaiCompatible().getChatModel(), client::chat);
      }
      default -> throw new ProviderException("Unknown LLM provider: " + provider);
    };
  }

  @Bean
  EmbeddingProvider embeddingProvider(RagProperties properties, HttpJsonClient http) {
    String provider = normalize(properties.getEmbedding().getProvider());
    return switch (provider) {
      case "mock" -> new DeterministicEmbeddingProvider();
      case "ollama" -> {
        OllamaClient client =
            new OllamaClient(http, properties.getOllama().getBaseUrl(), properties.getOllama().getApiKey());
        yield new NamedEmbeddingProvider(
            "ollama", properties.getOllama().getEmbeddingModel(), client::embed);
      }
      case "openai-compatible" -> {
        OpenAiCompatibleClient client =
            new OpenAiCompatibleClient(
                http,
                properties.getOpenaiCompatible().getBaseUrl(),
                properties.getOpenaiCompatible().getApiKey());
        yield new NamedEmbeddingProvider(
            "openai-compatible", properties.getOpenaiCompatible().getEmbeddingModel(), client::embed);
      }
      case "ollama-cloud" ->
          throw new ProviderException(
              "Ollama Cloud has no embedding models. Set RAG_EMBEDDING_PROVIDER to ollama, openai-compatible, or mock.");
      default -> throw new ProviderException("Unknown embedding provider: " + provider);
    };
  }

  @Bean
  VectorStore vectorStore(
      RagProperties properties,
      PersistenceService db,
      DataSource dataSource,
      org.springframework.beans.factory.ObjectProvider<PostgresSchemaInitializer> schema) {
    // Create the schema initializer before the first pgvector statement.
    schema.ifAvailable(initializer -> {});
    if ("pgvector".equalsIgnoreCase(properties.getVectorStore())) {
      PgVectorStore store = new PgVectorStore(dataSource, db);
      store.initialize();
      return store;
    }
    return new H2VectorStore(db);
  }

  private static String normalize(String provider) {
    return provider == null || provider.isBlank() ? "mock" : provider.trim().toLowerCase();
  }

  private static void requireKey(String key, String envName) {
    if (key == null || key.isBlank()) {
      throw new ProviderException(envName + " is required for the ollama-cloud chat profile");
    }
  }
}
