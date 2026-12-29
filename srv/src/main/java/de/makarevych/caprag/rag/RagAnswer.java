package de.makarevych.caprag.rag;

import de.makarevych.caprag.vector.VectorHit;
import java.util.List;

public record RagAnswer(
    String answer,
    boolean hasSufficientContext,
    List<VectorHit> citations,
    String provider,
    String model,
    int latencyMs,
    String auditStatus) {}
