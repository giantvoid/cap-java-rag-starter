package de.makarevych.caprag.ingestion;

import java.util.List;

final class TextParser {

  private TextParser() {}

  static List<ExtractedSection> parse(String text) {
    String trimmed = text == null ? "" : text.trim();
    if (trimmed.isEmpty()) {
      return List.of();
    }
    return List.of(new ExtractedSection(null, null, trimmed));
  }
}
