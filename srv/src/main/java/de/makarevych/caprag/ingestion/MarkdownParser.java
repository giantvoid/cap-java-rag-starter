package de.makarevych.caprag.ingestion;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Splits Markdown on ATX headings and keeps the heading as the section title. */
final class MarkdownParser {

  private static final Pattern HEADING = Pattern.compile("^(#{1,6})\\s+(.*\\S)\\s*$");

  private MarkdownParser() {}

  static List<ExtractedSection> parse(String markdown) {
    List<ExtractedSection> sections = new ArrayList<>();
    String title = null;
    StringBuilder body = new StringBuilder();
    for (String line : markdown.split("\\R", -1)) {
      Matcher matcher = HEADING.matcher(line);
      if (matcher.matches()) {
        addSection(sections, title, body);
        title = matcher.group(2).trim();
        body.setLength(0);
      } else {
        if (!body.isEmpty()) {
          body.append('\n');
        }
        body.append(line);
      }
    }
    addSection(sections, title, body);
    return sections;
  }

  private static void addSection(List<ExtractedSection> sections, String title, StringBuilder body) {
    String text = body.toString().trim();
    if (!text.isEmpty()) {
      sections.add(new ExtractedSection(title, null, text));
    }
  }
}
