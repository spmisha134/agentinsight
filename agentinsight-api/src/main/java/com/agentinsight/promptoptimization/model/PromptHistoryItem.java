package com.agentinsight.promptoptimization.model;

import com.agentinsight.contextrecommendation.model.RecommendationMode;

public record PromptHistoryItem(
    String id,
    String repositoryId,
    String task,
    String specPath,
    TargetAgent targetAgent,
    PromptSizeMode sizeMode,
    String promptText,
    boolean usedContextRecommendations,
    RecommendationMode contextRecommendationMode,
    int estimatedTokenReduction,
    long createdAtMs
) {}

