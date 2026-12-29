package de.makarevych.caprag.ingestion;

/** Chunk produced by {@link TextChunker} before it is persisted. */
public record ChunkDraft(
    int chunkIndex, String sectionTitle, Integer pageNumber, String content, int tokenCount) {}
