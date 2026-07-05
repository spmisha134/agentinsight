package com.agentinsight.taskcontext.model;

import java.math.BigDecimal;

public record TokenEstimate(
    int recommendedContextTokens,
    Integer historicalAverageTokens,
    Integer potentialReductionPercent,
    BigDecimal estimatedCost,
    BigDecimal estimatedSavings
) {}
