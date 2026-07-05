package com.agentinsight.contextrecommendation.model;

public record ContextRecommendationItem(
    String path,
    ContextItemType type,
    RecommendationSource source,
    double confidence,
    String reason
) {}

