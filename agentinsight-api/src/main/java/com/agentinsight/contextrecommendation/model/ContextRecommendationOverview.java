package com.agentinsight.contextrecommendation.model;

import java.time.Instant;
import java.util.List;

public record ContextRecommendationOverview(
    RecommendationMode mode,
    boolean repositoryAnalysisAvailable,
    boolean historicalDataAvailable,
    boolean recommendationsGenerated,
    int recommendedFileCount,
    int ignoredFileCount,
    int estimatedTokenReduction,
    Instant lastAnalyzedAt,
    List<String> warnings
) {}

