package com.agentinsight.promptoptimization.model;

public record PromptComparisonRequest(
    String promptA,
    String promptB,
    TargetAgent targetAgent,
    String repositoryId
) {
    public PromptComparisonRequest {
        targetAgent = targetAgent == null ? TargetAgent.GENERIC : targetAgent;
    }
}

