package com.agentinsight.mcp.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public final class McpModels {
    private McpModels() {}

    public record RecentSessionsResponse(List<SessionSummaryResponse> sessions) {}

    public record SearchSessionsResponse(String query, List<SessionSummaryResponse> results) {}

    public record SessionSummaryResponse(
        String sessionId,
        String title,
        String repository,
        String cwd,
        String branch,
        String model,
        long createdAtMs,
        long updatedAtMs,
        long tokensUsed,
        BigDecimal estimatedCost
    ) {}

    public record SessionDetailResponse(
        SessionSummaryResponse session,
        String dataCompleteness,
        int totalEvents,
        List<String> eventTypes,
        List<String> warnings,
        Map<String, Object> evidence
    ) {}

    public record TokenUsageResponse(
        long totalSessions,
        long totalTokens,
        BigDecimal estimatedCost,
        BigDecimal cacheSavings,
        List<ModelTokenSummary> models
    ) {}

    public record ModelTokenSummary(String model, long sessions, long tokens, BigDecimal estimatedCost) {}

    public record RepositorySummaryResponse(
        String repository,
        long sessions,
        long tokens,
        BigDecimal estimatedCost,
        String dataCompleteness,
        List<String> warnings
    ) {}

    public record RecommendContextRequest(String repositoryId, String task, RecommendOptions options) {}

    public record RecommendOptions(Integer maxFiles, Integer maxEstimatedTokens, Boolean includeTests, Boolean includeDocs, Boolean includePrompt) {}

    public record RecommendContextResponse(
        String recommendationId,
        String repositoryId,
        String task,
        String taskType,
        double confidence,
        List<String> extractedKeywords,
        List<RecommendedFileResponse> recommendedFiles,
        List<String> warnings,
        String suggestedPrompt,
        Instant generatedAt
    ) {}

    public record RecommendedFileResponse(
        String path,
        String role,
        String reason,
        double confidence,
        int estimatedTokens,
        int historicalSupportCount,
        boolean required
    ) {}
}
