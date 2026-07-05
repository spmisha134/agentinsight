package com.agentinsight.taskcontext.model;

import java.util.List;

public record ContextRecommendation(
    String id,
    String repositoryId,
    String task,
    TaskClassification classification,
    List<RecommendedFile> recommendedFiles,
    List<AvoidedPath> avoidedPaths,
    OptimizedPrompt optimizedPrompt,
    TokenEstimate tokenEstimate,
    long createdAtMs
) {}
