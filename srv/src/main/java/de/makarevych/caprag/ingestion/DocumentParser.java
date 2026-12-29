package de.makarevych.caprag.ingestion;

import java.util.List;
import java.util.Locale;

/** Extracts plain-text sections from an uploaded Markdown, text, or PDF file. */
public class DocumentParser {

  public List<ExtractedSection> parse(String fileName, String mimeType, byte[] bytes) {
    String kind = detectKind(fileName, mimeType);
    return switch (kind) {
      case "markdown" -> MarkdownParser.parse(new String(bytes, java.nio.charset.StandardCharsets.UTF_8));
      case "text" -> TextParser.parse(new String(bytes, java.nio.charset.StandardCharsets.UTF_8));
      case "pdf" -> PdfParser.parse(bytes);
      default -> throw new IngestionException("Unsupported document type: " + mimeType + " (" + fileName + ")");
    };
  }

  static String detectKind(String fileName, String mimeType) {
    String mime = mimeType == null ? "" : mimeType.toLowerCase(Locale.ROOT).trim();
    String name = fileName == null ? "" : fileName.toLowerCase(Locale.ROOT);
    if (mime.equals("application/pdf") || name.endsWith(".pdf")) {
      return "pdf";
    }
    if (mime.equals("text/markdown")
        || mime.equals("text/x-markdown")
        || name.endsWith(".md")
        || name.endsWith(".markdown")) {
      return "markdown";
    }
    if (mime.equals("text/plain") || mime.isEmpty() || name.endsWith(".txt")) {
      return "text";
    }
    throw new IngestionException("Unsupported document type: " + mimeType + " (" + fileName + ")");
  }
}
