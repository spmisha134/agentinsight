package com.agentinsight.contextrecommendation.service;

public record ContextRecommendationRequest(
    String repositoryId,
    String task,
    String specPath,
    int limit
) {
    public ContextRecommendationRequest {
        if (limit <= 0) {
            limit = 25;
        }
    }
}

