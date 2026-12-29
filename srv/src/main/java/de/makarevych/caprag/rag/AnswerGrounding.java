package de.makarevych.caprag.rag;

import de.makarevych.caprag.vector.VectorHit;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Turns a model reply into a structural grounded-or-declined result. Retrieval
 * scores alone are not enough: mock and real embeddings can still return
 * unrelated chunks above the minimum score.
 */
final class AnswerGrounding {

  static final String NO_CONTEXT_SENTINEL = "NO_CONTEXT";

  private static final Pattern CITATION = Pattern.compile("\\[(\\d+)\\]");
  private static final int DECLINE_MAX_CHARS = 280;

  private AnswerGrounding() {}

  static boolean declines(String answer) {
    String text = answer == null ? "" : answer.trim();
    if (text.isEmpty()) {
      return true;
    }
    String upper = text.toUpperCase(Locale.ROOT);
    if (upper.equals(NO_CONTEXT_SENTINEL) || upper.startsWith(NO_CONTEXT_SENTINEL)) {
      return true;
    }
    if (text.length() > DECLINE_MAX_CHARS) {
      return false;
    }
    String lower = text.toLowerCase(Locale.ROOT);
    return lower.contains("not enough context")
        || lower.contains("nicht genügend kontext")
        || lower.contains("nicht genug kontext")
        || lower.contains("no supporting documents")
        || lower.contains("keine ausreichenden");
  }

  /**
   * Keeps only sources the answer cites as {@code [n]}. If the model answered
   * without numeric citations, the retrieved hits stay so a grounded reply
   * still shows its sources.
   */
  static List<VectorHit> usedCitations(String answer, List<VectorHit> hits) {
    if (hits == null || hits.isEmpty()) {
      return List.of();
    }
    Set<Integer> indexes = citedIndexes(answer, hits.size());
    if (indexes.isEmpty()) {
      return List.copyOf(hits);
    }
    List<VectorHit> used = new ArrayList<>();
    for (int index : indexes) {
      used.add(hits.get(index - 1));
    }
    return used;
  }

  static Set<Integer> citedIndexes(String answer, int sourceCount) {
    Set<Integer> indexes = new LinkedHashSet<>();
    if (answer == null || sourceCount < 1) {
      return indexes;
    }
    Matcher matcher = CITATION.matcher(answer);
    while (matcher.find()) {
      int index = Integer.parseInt(matcher.group(1));
      if (index >= 1 && index <= sourceCount) {
        indexes.add(index);
      }
    }
    return indexes;
  }
}
