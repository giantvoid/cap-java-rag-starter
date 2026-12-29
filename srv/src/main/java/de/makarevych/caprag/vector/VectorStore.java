package de.makarevych.caprag.vector;

import java.util.List;

/** Stores chunk embeddings and returns the nearest neighbours by cosine similarity. */
public interface VectorStore {

  void upsert(String chunkId, String documentId, float[] embedding);

  void deleteByDocument(String documentId);

  List<VectorHit> search(float[] query, int topK);
}
