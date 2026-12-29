package de.makarevych.caprag.vector;

/** One retrieved chunk with citation metadata and a cosine score. */
public record VectorHit(
    String chunkId,
    String documentId,
    String documentTitle,
    String sectionTitle,
    Integer pageNumber,
    String content,
    double score) {}
