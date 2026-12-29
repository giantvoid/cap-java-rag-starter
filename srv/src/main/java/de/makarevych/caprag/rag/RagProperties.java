package de.makarevych.caprag.rag;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "rag")
public class RagProperties {

  private final Llm llm = new Llm();
  private final Embedding embedding = new Embedding();
  private final Retrieval retrieval = new Retrieval();
  private final Endpoint ollama = new Endpoint();
  private final Endpoint openaiCompatible = new Endpoint();
  private final Endpoint ollamaCloud = new Endpoint();
  private String vectorStore = "h2";
  private final Seed seed = new Seed();

  public Llm getLlm() {
    return llm;
  }

  public Embedding getEmbedding() {
    return embedding;
  }

  public Retrieval getRetrieval() {
    return retrieval;
  }

  public Endpoint getOllama() {
    return ollama;
  }

  public Endpoint getOpenaiCompatible() {
    return openaiCompatible;
  }

  public Endpoint getOllamaCloud() {
    return ollamaCloud;
  }

  public String getVectorStore() {
    return vectorStore;
  }

  public Seed getSeed() {
    return seed;
  }

  public void setVectorStore(String vectorStore) {
    this.vectorStore = vectorStore;
  }

  public static class Seed {
    private boolean enabled = false;

    public boolean isEnabled() {
      return enabled;
    }

    public void setEnabled(boolean enabled) {
      this.enabled = enabled;
    }
  }

  public static class Llm {
    private String provider = "mock";

    public String getProvider() {
      return provider;
    }

    public void setProvider(String provider) {
      this.provider = provider;
    }
  }

  public static class Embedding {
    private String provider = "mock";

    public String getProvider() {
      return provider;
    }

    public void setProvider(String provider) {
      this.provider = provider;
    }
  }

  public static class Retrieval {
    private int defaultTopK = 3;
    private int maxTopK = 10;
    private double minScore = 0.25;

    public int getDefaultTopK() {
      return defaultTopK;
    }

    public void setDefaultTopK(int defaultTopK) {
      this.defaultTopK = defaultTopK;
    }

    public int getMaxTopK() {
      return maxTopK;
    }

    public void setMaxTopK(int maxTopK) {
      this.maxTopK = maxTopK;
    }

    public double getMinScore() {
      return minScore;
    }

    public void setMinScore(double minScore) {
      this.minScore = minScore;
    }
  }

  public static class Endpoint {
    private String baseUrl = "";
    private String apiKey = "";
    private String chatModel = "";
    private String embeddingModel = "";

    public String getBaseUrl() {
      return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
      this.baseUrl = baseUrl;
    }

    public String getApiKey() {
      return apiKey;
    }

    public void setApiKey(String apiKey) {
      this.apiKey = apiKey;
    }

    public String getChatModel() {
      return chatModel;
    }

    public void setChatModel(String chatModel) {
      this.chatModel = chatModel;
    }

    public String getEmbeddingModel() {
      return embeddingModel;
    }

    public void setEmbeddingModel(String embeddingModel) {
      this.embeddingModel = embeddingModel;
    }
  }
}
