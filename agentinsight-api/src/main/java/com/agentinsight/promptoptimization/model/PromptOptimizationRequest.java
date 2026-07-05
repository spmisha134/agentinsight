package com.agentinsight.promptoptimization.model;

public record PromptOptimizationRequest(
    String task,
    String specPath,
    String repositoryId,
    TargetAgent targetAgent,
    PromptSizeMode sizeMode
) {
    public PromptOptimizationRequest {
        targetAgent = targetAgent == null ? TargetAgent.GENERIC : targetAgent;
        sizeMode = sizeMode == null ? PromptSizeMode.BALANCED : sizeMode;
    }
}

