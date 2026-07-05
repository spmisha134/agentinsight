package com.agentinsight.tokenwaste.model;

import java.util.List;

public record InstructionAnalysisResponse(
    EvidenceQuality evidenceQuality,
    List<WasteCause> issues,
    List<RecommendedAction> recommendations,
    List<String> warnings
) {
    public InstructionAnalysisResponse {
        issues = issues == null ? List.of() : List.copyOf(issues);
        recommendations = recommendations == null ? List.of() : List.copyOf(recommendations);
        warnings = warnings == null ? List.of() : List.copyOf(warnings);
    }
}
