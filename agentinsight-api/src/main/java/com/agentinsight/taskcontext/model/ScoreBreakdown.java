package com.agentinsight.taskcontext.model;

public record ScoreBreakdown(
    double lexicalScore,
    double historicalScore,
    double roleScore,
    double recencyScore,
    double feedbackScore,
    double dependencyScore,
    double penaltyScore,
    double finalScore
) {}
