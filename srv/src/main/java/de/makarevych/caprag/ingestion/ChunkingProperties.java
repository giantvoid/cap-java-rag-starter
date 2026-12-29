package de.makarevych.caprag.ingestion;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "rag.chunking")
public class ChunkingProperties {

  /** Target window size in whitespace-separated tokens. */
  private int targetTokens = 600;

  /** Tokens repeated at the start of the next chunk. */
  private int overlapTokens = 80;

  /** Maximum accepted upload size in bytes. */
  private int maxUploadBytes = 10 * 1024 * 1024;

  public int getTargetTokens() {
    return targetTokens;
  }

  public void setTargetTokens(int targetTokens) {
    this.targetTokens = targetTokens;
  }

  public int getOverlapTokens() {
    return overlapTokens;
  }

  public void setOverlapTokens(int overlapTokens) {
    this.overlapTokens = overlapTokens;
  }

  public int getMaxUploadBytes() {
    return maxUploadBytes;
  }

  public void setMaxUploadBytes(int maxUploadBytes) {
    this.maxUploadBytes = maxUploadBytes;
  }

  public void validate() {
    if (targetTokens < 1) {
      throw new IllegalArgumentException("rag.chunking.target-tokens must be at least 1");
    }
    if (overlapTokens < 0 || overlapTokens >= targetTokens) {
      throw new IllegalArgumentException(
          "rag.chunking.overlap-tokens must be >= 0 and smaller than target-tokens");
    }
    if (maxUploadBytes < 1) {
      throw new IllegalArgumentException("rag.chunking.max-upload-bytes must be at least 1");
    }
  }
}
