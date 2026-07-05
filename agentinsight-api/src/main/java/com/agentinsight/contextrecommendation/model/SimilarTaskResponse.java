package com.agentinsight.contextrecommendation.model;

import java.util.List;

public record SimilarTaskResponse(
    RecommendationMode mode,
    boolean historicalDataAvailable,
    List<SimilarTaskItem> similarTasks,
    String message
) {}

