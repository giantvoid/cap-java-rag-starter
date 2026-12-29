package de.makarevych.caprag.rag;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.makarevych.caprag.provider.DeterministicEmbeddingProvider;
import de.makarevych.caprag.provider.MockLlmProvider;
import de.makarevych.caprag.vector.CosineSimilarity;
import de.makarevych.caprag.vector.VectorHit;
import java.util.List;
import org.junit.jupiter.api.Test;

class RagCoreTest {

  @Test
  void cosineSimilarityIsOneForIdenticalVectors() {
    float[] vector = new DeterministicEmbeddingProvider().embed("travel approval");
    assertEquals(1.0, CosineSimilarity.score(vector, vector), 1e-6);
  }

  @Test
  void relatedTextScoresHigherThanUnrelatedText() {
    DeterministicEmbeddingProvider embeddings = new DeterministicEmbeddingProvider();
    float[] query = embeddings.embed("travel approval limit");
    float[] related = embeddings.embed("Travel approval trips need manager approval");
    float[] unrelated = embeddings.embed("quantum banana spaceship");
    assertTrue(CosineSimilarity.score(query, related) > CosineSimilarity.score(query, unrelated));
  }

  @Test
  void promptRequiresSourcesAndListsExcerpts() {
    PromptBuilder builder = new PromptBuilder();
    String system = builder.systemPrompt();
    String user =
        builder.userPrompt(
            "Who approves travel?",
            List.of(
                new VectorHit(
                    "c1",
                    "d1",
                    "Travel Policy",
                    "Travel approval",
                    null,
                    "Trips above 500 EUR need manager approval.",
                    0.91)));

    assertTrue(system.contains("Answer only from the numbered sources"));
    assertTrue(user.contains("[1] Document: Travel Policy"));
    assertTrue(user.contains("Excerpt: Trips above 500 EUR need manager approval."));
  }

  @Test
  void mockLlmQuotesTheFirstExcerpt() {
    String answer =
        new MockLlmProvider()
            .complete(
                "system",
                "Question: Who approves?\n\nSources:\n[1] Document: Travel\nExcerpt: Manager approval is required.");
    assertTrue(answer.contains("Manager approval is required."));
  }
}
