package com.agentinsight.taskcontext.model;

public record RecommendationFeedback(
    String id,
    String recommendationId,
    String repositoryId,
    String filePath,
    FeedbackType feedbackType,
    String comment,
    long createdAtMs
) {}
