package com.agentinsight.tokenwaste.model;

import java.math.BigDecimal;
import java.util.List;

public record WasteCause(
    WasteCategory type,
    Severity severity,
    long estimatedWasteTokens,
    BigDecimal estimatedCostImpact,
    String explanation,
    List<EvidenceItem> evidenceItems,
    EvidenceQuality confidence
) {
    public WasteCause {
        estimatedCostImpact = estimatedCostImpact == null ? BigDecimal.ZERO : estimatedCostImpact;
        evidenceItems = evidenceItems == null ? List.of() : List.copyOf(evidenceItems);
    }
}
