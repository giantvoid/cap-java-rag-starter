package de.makarevych.caprag.ingestion;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

/** Extracts one section per PDF page. Page numbers are 1-based. */
final class PdfParser {

  private PdfParser() {}

  static List<ExtractedSection> parse(byte[] bytes) {
    try (PDDocument document = Loader.loadPDF(bytes)) {
      PDFTextStripper stripper = new PDFTextStripper();
      List<ExtractedSection> sections = new ArrayList<>();
      int pages = document.getNumberOfPages();
      for (int page = 1; page <= pages; page++) {
        stripper.setStartPage(page);
        stripper.setEndPage(page);
        String text = stripper.getText(document).trim();
        if (!text.isEmpty()) {
          sections.add(new ExtractedSection("Page " + page, page, text));
        }
      }
      return sections;
    } catch (IOException e) {
      throw new IngestionException("PDF text extraction failed: " + e.getMessage(), e);
    }
  }
}
