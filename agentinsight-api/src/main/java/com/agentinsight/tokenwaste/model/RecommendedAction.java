package com.agentinsight.tokenwaste.model;

import java.util.List;

public record RecommendedAction(
    String id,
    String title,
    String description,
    WasteCategory category,
    List<EvidenceItem> evidenceItems,
    ImpactEstimate impactEstimate,
    Effort effort,
    Risk risk,
    EvidenceQuality confidence,
    String beforeExample,
    String afterExample,
    String verification
) {
    public RecommendedAction {
        evidenceItems = evidenceItems == null ? List.of() : List.copyOf(evidenceItems);
    }
}
