package com.agentinsight.tokenwaste.model;

public record EvidenceItem(
    String id,
    EvidenceSource source,
    WasteCategory category,
    String observedValue,
    String baselineValue,
    String delta,
    String unit,
    EvidenceQuality confidence,
    String explanation,
    String relatedPath,
    String relatedStepId
) {}
