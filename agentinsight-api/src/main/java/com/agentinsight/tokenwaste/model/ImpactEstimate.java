package com.agentinsight.tokenwaste.model;

import java.math.BigDecimal;

public record ImpactEstimate(
    long estimatedTokenSaving,
    BigDecimal estimatedCostSaving,
    double estimatedReductionPercent,
    EvidenceQuality confidence,
    String calculationExplanation
) {
    public ImpactEstimate {
        estimatedCostSaving = estimatedCostSaving == null ? BigDecimal.ZERO : estimatedCostSaving;
    }
}
