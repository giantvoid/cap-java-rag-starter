package de.makarevych.caprag.ingestion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;

class DocumentParserTest {

  private final DocumentParser parser = new DocumentParser();

  @Test
  void markdownKeepsHeadingAsSectionTitle() {
    String markdown =
        """
        # Travel approval
        Trips above 500 EUR need manager approval.

        ## Hotel
        Book the company rate.
        """;

    List<ExtractedSection> sections =
        parser.parse("travel-policy.md", "text/markdown", markdown.getBytes(StandardCharsets.UTF_8));

    assertEquals(2, sections.size());
    assertEquals("Travel approval", sections.get(0).title());
    assertTrue(sections.get(0).text().contains("500 EUR"));
    assertEquals("Hotel", sections.get(1).title());
  }

  @Test
  void plainTextIsOneSection() {
    List<ExtractedSection> sections =
        parser.parse("notes.txt", "text/plain", "Named accounts only.".getBytes(StandardCharsets.UTF_8));

    assertEquals(1, sections.size());
    assertEquals("Named accounts only.", sections.get(0).text());
  }

  @Test
  void pdfExtractsPageNumber() throws Exception {
    byte[] pdf = pdfWithText("Use named accounts.");

    List<ExtractedSection> sections = parser.parse("security.pdf", "application/pdf", pdf);

    assertEquals(1, sections.size());
    assertEquals(1, sections.get(0).pageNumber());
    assertTrue(sections.get(0).text().contains("named accounts"));
  }

  @Test
  void rejectsUnsupportedType() {
    assertThrows(
        IngestionException.class,
        () -> parser.parse("sheet.xlsx", "application/vnd.ms-excel", new byte[] {1, 2, 3}));
  }

  @Test
  void hashIsStableSha256() {
    String hash = ContentHasher.sha256Hex("same");
    assertEquals(64, hash.length());
    assertEquals(hash, ContentHasher.sha256Hex("same"));
    assertTrue(!hash.equals(ContentHasher.sha256Hex("other")));
  }

  private static byte[] pdfWithText(String text) throws Exception {
    try (PDDocument document = new PDDocument();
        ByteArrayOutputStream out = new ByteArrayOutputStream()) {
      PDPage page = new PDPage();
      document.addPage(page);
      try (PDPageContentStream stream = new PDPageContentStream(document, page)) {
        stream.beginText();
        stream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
        stream.newLineAtOffset(50, 700);
        stream.showText(text);
        stream.endText();
      }
      document.save(out);
      return out.toByteArray();
    }
  }
}
