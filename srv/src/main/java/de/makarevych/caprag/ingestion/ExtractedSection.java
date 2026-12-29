package de.makarevych.caprag.ingestion;

/** One contiguous text region with optional citation metadata. */
public record ExtractedSection(String title, Integer pageNumber, String text) {}
