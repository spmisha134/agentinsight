package com.agentinsight.tokenwaste.model;

import java.math.BigDecimal;

public record TopWasteCause(
    WasteCategory type,
    long estimatedWasteTokens,
    BigDecimal estimatedCostImpact,
    int sessionCount,
    String recommendedFix
) {
    public TopWasteCause {
        estimatedCostImpact = estimatedCostImpact == null ? BigDecimal.ZERO : estimatedCostImpact;
    }
}
