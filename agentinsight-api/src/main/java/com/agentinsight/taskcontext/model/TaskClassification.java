package com.agentinsight.taskcontext.model;

import java.util.List;

public record TaskClassification(
    String id,
    String repositoryId,
    String rawTask,
    TaskType taskType,
    double taskTypeConfidence,
    List<DomainCandidate> domainCandidates,
    List<String> extractedKeywords,
    long createdAtMs
) {}
