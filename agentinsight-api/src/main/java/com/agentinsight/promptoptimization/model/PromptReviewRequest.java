package com.agentinsight.promptoptimization.model;

public record PromptReviewRequest(
    String prompt,
    TargetAgent targetAgent,
    String repositoryId
) {
    public PromptReviewRequest {
        targetAgent = targetAgent == null ? TargetAgent.GENERIC : targetAgent;
    }
}

