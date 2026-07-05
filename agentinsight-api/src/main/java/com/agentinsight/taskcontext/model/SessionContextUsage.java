package com.agentinsight.taskcontext.model;

import java.math.BigDecimal;
import java.util.List;

public record SessionContextUsage(
    String id,
    String sessionId,
    String repositoryId,
    String providerName,
    String modelName,
    String taskType,
    String prompt,
    List<String> promptKeywords,
    List<FileInteraction> filesRead,
    List<FileInteraction> filesModified,
    List<FileInteraction> filesSearched,
    List<String> commands,
    long totalInputTokens,
    long totalOutputTokens,
    long cachedTokens,
    BigDecimal estimatedCost,
    String outcome,
    long sourceCreatedAtMs,
    long sourceUpdatedAtMs,
    long createdAtMs,
    long updatedAtMs
) {}
