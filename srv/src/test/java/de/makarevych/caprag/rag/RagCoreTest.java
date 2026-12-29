package de.makarevych.caprag.rag;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
    assertTrue(system.contains("NO_CONTEXT"));
    assertTrue(user.contains("[1] Document: Travel Policy"));
    assertTrue(user.contains("Excerpt: Trips above 500 EUR need manager approval."));
  }

  @Test
  void mockLlmQuotesTheMatchingExcerptAndCitesIt() {
    String answer =
        new MockLlmProvider()
            .complete(
                "system",
                """
                Question: Who needs manager approval?

                Sources:
                [1] Document: Travel
                Excerpt: Second-class rail is the default.

                [2] Document: Travel
                Excerpt: Manager approval is required.
                """);
    assertTrue(answer.contains("Manager approval is required."));
    assertTrue(answer.contains("[2]"));
  }

  @Test
  void mockLlmDeclinesWhenTheQuestionDoesNotMatchTheSources() {
    String answer =
        new MockLlmProvider()
            .complete(
                "system",
                """
                Question: What is the capital of France?

                Sources:
                [1] Document: Travel
                Excerpt: Trips above 500 EUR need manager approval.
                """);
    assertEquals("NO_CONTEXT", answer);
  }

  @Test
  void declineDetectionCoversSentinelAndModelPhrases() {
    assertTrue(AnswerGrounding.declines("NO_CONTEXT"));
    assertTrue(AnswerGrounding.declines("There is not enough context."));
    assertTrue(AnswerGrounding.declines("Dazu gibt es nicht genügend Kontext."));
    assertFalse(AnswerGrounding.declines("Trips above 500 EUR need manager approval. [1]"));
  }

  @Test
  void usedCitationsKeepOnlySourcesNamedInTheAnswer() {
    List<VectorHit> hits =
        List.of(
            new VectorHit("c1", "d1", "Travel", "Rail", null, "Second-class rail.", 0.59),
            new VectorHit("c2", "d1", "Travel", "Approval", null, "Manager approval.", 0.41));
    List<VectorHit> used = AnswerGrounding.usedCitations("Manager approval is required. [2]", hits);
    assertEquals(1, used.size());
    assertEquals("c2", used.get(0).chunkId());
  }
}
