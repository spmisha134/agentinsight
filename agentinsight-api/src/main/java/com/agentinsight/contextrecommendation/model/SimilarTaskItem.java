package com.agentinsight.contextrecommendation.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record SimilarTaskItem(
    String sessionId,
    String taskTitle,
    String promptSummary,
    List<String> filesRead,
    List<String> filesModified,
    long tokensUsed,
    BigDecimal estimatedCost,
    Instant createdAt
) {}

