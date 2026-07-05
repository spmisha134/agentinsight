package com.agentinsight.tokenwaste.model;

import java.math.BigDecimal;
import java.util.List;

public record TokenWasteOverview(
    int totalSessionsAnalyzed,
    long estimatedWasteTokens,
    BigDecimal estimatedPotentialSavings,
    double averageWasteRatio,
    int highWasteSessions,
    int cacheEfficiencyWarnings,
    List<TopWasteCause> topCauses
) {
    public TokenWasteOverview {
        estimatedPotentialSavings = estimatedPotentialSavings == null ? BigDecimal.ZERO : estimatedPotentialSavings;
        topCauses = topCauses == null ? List.of() : List.copyOf(topCauses);
    }
}
