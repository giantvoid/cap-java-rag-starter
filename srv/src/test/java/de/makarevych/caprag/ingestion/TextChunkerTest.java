package de.makarevych.caprag.ingestion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class TextChunkerTest {

  private final TextChunker chunker = new TextChunker();

  @Test
  void splitsWithOverlapAndKeepsSectionMetadata() {
    ChunkingProperties properties = new ChunkingProperties();
    properties.setTargetTokens(5);
    properties.setOverlapTokens(2);

    List<ChunkDraft> chunks =
        chunker.chunk(
            List.of(new ExtractedSection("Travel", null, "one two three four five six seven")),
            properties);

    assertEquals(2, chunks.size());
    assertEquals("one two three four five", chunks.get(0).content());
    assertEquals("four five six seven", chunks.get(1).content());
    assertEquals("Travel", chunks.get(0).sectionTitle());
    assertEquals(0, chunks.get(0).chunkIndex());
    assertEquals(1, chunks.get(1).chunkIndex());
    assertEquals(5, chunks.get(0).tokenCount());
    assertEquals(4, chunks.get(1).tokenCount());
  }

  @Test
  void keepsPdfPageNumber() {
    ChunkingProperties properties = new ChunkingProperties();
    properties.setTargetTokens(10);
    properties.setOverlapTokens(0);

    List<ChunkDraft> chunks =
        chunker.chunk(List.of(new ExtractedSection("Page 2", 2, "alpha beta")), properties);

    assertEquals(1, chunks.size());
    assertEquals(2, chunks.get(0).pageNumber());
  }

  @Test
  void rejectsOverlapThatDoesNotAdvance() {
    ChunkingProperties properties = new ChunkingProperties();
    properties.setTargetTokens(4);
    properties.setOverlapTokens(4);
    assertThrows(IllegalArgumentException.class, properties::validate);
  }

  @Test
  void emptyTextProducesNoChunks() {
    assertTrue(chunker.chunk(List.of(new ExtractedSection(null, null, "  ")), defaults()).isEmpty());
  }

  private static ChunkingProperties defaults() {
    return new ChunkingProperties();
  }
}
