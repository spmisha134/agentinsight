package com.agentinsight.promptoptimization.model;

import java.util.List;

public record PromptReviewResponse(
    int overallScore,
    PromptWasteLevel estimatedWasteLevel,
    List<PromptIssue> issues,
    String suggestedPrompt
) {}

