package com.agentinsight.tokenwaste.model;

import java.time.Instant;
import java.util.List;

public record TokenWasteReport(
    String sessionId,
    long totalTokens,
    long inputTokens,
    long outputTokens,
    long cachedTokens,
    long estimatedUsefulTokens,
    long estimatedWasteTokens,
    double wasteRatio,
    EvidenceQuality evidenceQuality,
    List<WasteCause> topCauses,
    List<RecommendedAction> recommendations,
    List<String> warnings,
    Instant generatedAt
) {
    public TokenWasteReport {
        topCauses = topCauses == null ? List.of() : List.copyOf(topCauses);
        recommendations = recommendations == null ? List.of() : List.copyOf(recommendations);
        warnings = warnings == null ? List.of() : List.copyOf(warnings);
        generatedAt = generatedAt == null ? Instant.now() : generatedAt;
    }
}
