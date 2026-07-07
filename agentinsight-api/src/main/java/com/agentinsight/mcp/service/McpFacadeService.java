package com.agentinsight.mcp.service;

import com.agentinsight.agentsessionreplay.model.ReplaySession;
import com.agentinsight.agentsessionreplay.service.AgentSessionReplayService;
import com.agentinsight.agentsessionreplay.service.ReplayRedactionOptions;
import com.agentinsight.dashboard.model.RepositoryStat;
import com.agentinsight.dashboard.service.DashboardService;
import com.agentinsight.mcp.model.McpModels.ModelTokenSummary;
import com.agentinsight.mcp.model.McpModels.RecentSessionsResponse;
import com.agentinsight.mcp.model.McpModels.RecommendContextRequest;
import com.agentinsight.mcp.model.McpModels.RecommendContextResponse;
import com.agentinsight.mcp.model.McpModels.RecommendedFileResponse;
import com.agentinsight.mcp.model.McpModels.RepositorySummaryResponse;
import com.agentinsight.mcp.model.McpModels.SearchSessionsResponse;
import com.agentinsight.mcp.model.McpModels.SessionDetailResponse;
import com.agentinsight.mcp.model.McpModels.SessionSummaryResponse;
import com.agentinsight.mcp.model.McpModels.TokenUsageResponse;
import com.agentinsight.session.model.SessionSummary;
import com.agentinsight.taskcontext.model.ContextRecommendation;
import com.agentinsight.taskcontext.model.RecommendedFile;
import com.agentinsight.taskcontext.service.AnalyzeOptions;
import com.agentinsight.taskcontext.service.ContextRecommendationEngine;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class McpFacadeService {
    private static final int DEFAULT_RECENT_LIMIT = 10;
    private static final int MAX_RECENT_LIMIT = 50;

    private final DashboardService dashboardService;
    private final AgentSessionReplayService replayService;
    private final ContextRecommendationEngine recommendationEngine;

    public McpFacadeService(DashboardService dashboardService, AgentSessionReplayService replayService, ContextRecommendationEngine recommendationEngine) {
        this.dashboardService = dashboardService;
        this.replayService = replayService;
        this.recommendationEngine = recommendationEngine;
    }

    public RecentSessionsResponse recentSessions(int limit) {
        return new RecentSessionsResponse(dashboardService.sessions().stream()
            .sorted(Comparator.comparingLong(SessionSummary::updatedAtMs).reversed())
            .limit(boundedLimit(limit))
            .map(this::toSummary)
            .toList());
    }

    public Optional<SessionDetailResponse> session(String sessionId) {
        Optional<SessionSummaryResponse> summary = dashboardService.sessions().stream()
            .filter(session -> session.id().equals(sessionId))
            .findFirst()
            .map(this::toSummary);
        if (summary.isEmpty()) {
            return Optional.empty();
        }
        return replayService.session(sessionId, 0, 25, null, ReplayRedactionOptions.defaults())
            .map(replay -> toDetail(summary.get(), replay));
    }

    public SearchSessionsResponse searchSessions(String query, int limit) {
        String normalized = query == null ? "" : query.strip().toLowerCase(Locale.ROOT);
        List<SessionSummaryResponse> results = dashboardService.sessions().stream()
            .filter(session -> normalized.isBlank() || matches(session, normalized))
            .sorted(Comparator.comparingLong(SessionSummary::updatedAtMs).reversed())
            .limit(boundedLimit(limit))
            .map(this::toSummary)
            .toList();
        return new SearchSessionsResponse(query == null ? "" : query, results);
    }

    public TokenUsageResponse tokenUsage() {
        var dashboard = dashboardService.dashboard();
        return new TokenUsageResponse(
            dashboard.totalSessions(),
            dashboard.totalTokens(),
            dashboard.estimatedCost(),
            dashboard.cacheSavings(),
            dashboard.models().stream()
                .map(model -> new ModelTokenSummary(model.model(), model.sessions(), model.tokens(), model.cost()))
                .toList()
        );
    }

    public Optional<RepositorySummaryResponse> repositorySummary(String repository) {
        String normalized = repository == null ? "" : repository.strip();
        Optional<RepositoryStat> stat = dashboardService.repositoryStats().stream()
            .filter(item -> item.repository().equals(normalized))
            .findFirst();
        return stat.map(item -> {
            var replay = replayService.repositorySummary(normalized);
            return new RepositorySummaryResponse(
                item.repository(),
                item.sessions(),
                item.tokens(),
                item.cost(),
                replay.map(value -> value.dataCompleteness()).orElse("not_available"),
                replay.map(value -> value.warnings()).orElse(List.of())
            );
        });
    }

    public RecommendContextResponse recommendContext(RecommendContextRequest request) {
        ContextRecommendation recommendation = recommendationEngine.analyze(
            request == null ? null : request.repositoryId(),
            request == null ? null : request.task(),
            analyzeOptions(request)
        );
        return new RecommendContextResponse(
            recommendation.id(),
            recommendation.repositoryId(),
            recommendation.task(),
            recommendation.classification().taskType().value(),
            recommendation.classification().taskTypeConfidence(),
            recommendation.classification().extractedKeywords(),
            recommendation.recommendedFiles().stream().map(this::toRecommendedFile).toList(),
            recommendation.recommendedFiles().isEmpty() ? List.of("No grounded previous context matched this task.") : List.of(),
            recommendation.optimizedPrompt().body(),
            Instant.ofEpochMilli(recommendation.createdAtMs())
        );
    }

    private AnalyzeOptions analyzeOptions(RecommendContextRequest request) {
        if (request == null || request.options() == null) {
            return AnalyzeOptions.defaults();
        }
        var options = request.options();
        return new AnalyzeOptions(
            valueOrDefault(options.maxFiles(), 12),
            valueOrDefault(options.maxEstimatedTokens(), 12_000),
            options.includeTests() == null || options.includeTests(),
            options.includeDocs() == null || options.includeDocs(),
            options.includePrompt() == null || options.includePrompt()
        );
    }

    private SessionDetailResponse toDetail(SessionSummaryResponse summary, ReplaySession replay) {
        return new SessionDetailResponse(
            summary,
            replay.dataCompleteness(),
            replay.metrics().totalEvents(),
            replay.events().stream().map(event -> event.eventType()).distinct().toList(),
            replay.warnings().stream().map(warning -> warning.code() + ": " + warning.message()).toList(),
            Map.of(
                "rawRolloutReturned", false,
                "rolloutPathPresent", replay.evidence().getOrDefault("rolloutPathPresent", false),
                "rolloutReadable", replay.evidence().getOrDefault("rolloutReadable", false)
            )
        );
    }

    private SessionSummaryResponse toSummary(SessionSummary session) {
        return new SessionSummaryResponse(
            session.id(),
            session.title(),
            label(session.repositoryUrl(), session.cwd()),
            session.cwd(),
            session.branch(),
            session.model(),
            session.createdAtMs(),
            session.updatedAtMs(),
            session.tokensUsed(),
            session.cost() == null ? BigDecimal.ZERO : session.cost().totalCost()
        );
    }

    private RecommendedFileResponse toRecommendedFile(RecommendedFile file) {
        return new RecommendedFileResponse(
            file.path(),
            file.role().value(),
            file.reason(),
            file.confidence(),
            file.estimatedTokens(),
            file.historicalSupportCount(),
            file.required()
        );
    }

    private boolean matches(SessionSummary session, String query) {
        return contains(session.id(), query)
            || contains(session.title(), query)
            || contains(session.cwd(), query)
            || contains(session.repositoryUrl(), query)
            || contains(session.branch(), query)
            || contains(session.model(), query);
    }

    private boolean contains(String value, String query) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(query);
    }

    private int boundedLimit(int limit) {
        if (limit <= 0) {
            return DEFAULT_RECENT_LIMIT;
        }
        return Math.min(limit, MAX_RECENT_LIMIT);
    }

    private int valueOrDefault(Integer value, int fallback) {
        return value == null ? fallback : value;
    }

    private String label(String repositoryUrl, String cwd) {
        if (repositoryUrl != null && !repositoryUrl.isBlank()) {
            return repositoryUrl.replace("git@github.com:", "github.com/").replace(".git", "");
        }
        if (cwd == null || cwd.isBlank()) {
            return "unknown";
        }
        return java.nio.file.Path.of(cwd).getFileName().toString();
    }
}
