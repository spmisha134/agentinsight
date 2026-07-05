package com.agentinsight.promptoptimization.model;

import com.agentinsight.contextrecommendation.model.RecommendationMode;
import java.util.List;

public record PromptOptimizationResponse(
    TargetAgent targetAgent,
    PromptSizeMode sizeMode,
    boolean usedContextRecommendations,
    RecommendationMode contextRecommendationMode,
    int estimatedTokenReduction,
    String prompt,
    List<String> contextToRead,
    List<String> contextToAvoid,
    List<String> warnings
) {}

