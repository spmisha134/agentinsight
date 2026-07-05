package com.agentinsight.taskcontext.model;

public record RecommendedFile(
    String path,
    FileRole role,
    String reason,
    double confidence,
    ScoreBreakdown scoreBreakdown,
    int estimatedTokens,
    int historicalSupportCount,
    boolean required
) {}
