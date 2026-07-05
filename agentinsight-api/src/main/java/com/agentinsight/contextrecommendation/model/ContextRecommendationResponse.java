package com.agentinsight.contextrecommendation.model;

import java.util.List;

public record ContextRecommendationResponse(
    RecommendationMode mode,
    double confidence,
    int estimatedTokenReduction,
    List<ContextRecommendationItem> recommendedItems,
    List<ContextRecommendationItem> ignoredItems,
    List<String> warnings
) {}

