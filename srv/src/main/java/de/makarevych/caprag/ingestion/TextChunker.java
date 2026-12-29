package de.makarevych.caprag.ingestion;

import java.util.ArrayList;
import java.util.List;

/**
 * Splits extracted sections into overlapping windows.
 *
 * <p>A token is a whitespace-separated word. This is deterministic and does not
 * depend on a model tokenizer.
 */
public class TextChunker {

  public List<ChunkDraft> chunk(List<ExtractedSection> sections, ChunkingProperties properties) {
    properties.validate();
    List<ChunkDraft> chunks = new ArrayList<>();
    int index = 0;
    for (ExtractedSection section : sections) {
      List<String> tokens = tokenize(section.text());
      if (tokens.isEmpty()) {
        continue;
      }
      int start = 0;
      while (start < tokens.size()) {
        int end = Math.min(tokens.size(), start + properties.getTargetTokens());
        List<String> window = tokens.subList(start, end);
        chunks.add(
            new ChunkDraft(
                index++,
                truncate(section.title(), 255),
                section.pageNumber(),
                String.join(" ", window),
                window.size()));
        if (end == tokens.size()) {
          break;
        }
        start = end - properties.getOverlapTokens();
      }
    }
    return chunks;
  }

  static List<String> tokenize(String text) {
    if (text == null || text.isBlank()) {
      return List.of();
    }
    return List.of(text.trim().split("\\s+"));
  }

  private static String truncate(String value, int max) {
    if (value == null || value.length() <= max) {
      return value;
    }
    return value.substring(0, max);
  }
}
