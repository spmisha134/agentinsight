package com.agentinsight.mcp.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.agentinsight.agentsessionreplay.model.ReplayMetricSummary;
import com.agentinsight.agentsessionreplay.model.ReplaySession;
import com.agentinsight.agentsessionreplay.service.AgentSessionReplayService;
import com.agentinsight.agentsessionreplay.service.ReplayRedactionOptions;
import com.agentinsight.cost.model.CostBreakdown;
import com.agentinsight.dashboard.model.DashboardResponse;
import com.agentinsight.dashboard.model.ModelStat;
import com.agentinsight.dashboard.model.RepositoryStat;
import com.agentinsight.dashboard.service.DashboardService;
import com.agentinsight.session.model.SessionSummary;
import com.agentinsight.taskcontext.service.ContextRecommendationEngine;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class McpFacadeServiceTest {
    private final DashboardService dashboardService = mock(DashboardService.class);
    private final AgentSessionReplayService replayService = mock(AgentSessionReplayService.class);
    private final ContextRecommendationEngine recommendationEngine = mock(ContextRecommendationEngine.class);
    private final McpFacadeService service = new McpFacadeService(dashboardService, replayService, recommendationEngine);

    @Test
    void returnsRecentSessionsAsCompactSummaries() {
        when(dashboardService.sessions()).thenReturn(List.of(
            session("old", "Old", "repo-old", 100),
            session("new", "New", "repo-new", 200)
        ));

        var response = service.recentSessions(10);

        assertThat(response.sessions()).extracting("sessionId").containsExactly("new", "old");
        assertThat(response.sessions().getFirst().estimatedCost()).isEqualByComparingTo("0.12");
    }

    @Test
    void searchesSessionSummaryFields() {
        when(dashboardService.sessions()).thenReturn(List.of(
            session("s1", "MCP implementation", "repo-a", 200),
            session("s2", "Dashboard work", "repo-b", 100)
        ));

        var response = service.searchSessions("mcp", 10);

        assertThat(response.results()).extracting("sessionId").containsExactly("s1");
    }

    @Test
    void returnsRedactedSessionDetailWithoutRawRollout() {
        when(dashboardService.sessions()).thenReturn(List.of(session("s1", "MCP implementation", "repo-a", 200)));
        when(replayService.session(org.mockito.ArgumentMatchers.eq("s1"), org.mockito.ArgumentMatchers.eq(0), org.mockito.ArgumentMatchers.eq(25), org.mockito.ArgumentMatchers.isNull(), org.mockito.ArgumentMatchers.any(ReplayRedactionOptions.class)))
            .thenReturn(Optional.of(new ReplaySession(
                "s1",
                "MCP implementation",
                "/work/repo-a",
                "repo-a",
                "main",
                "gpt-5",
                1,
                200,
                new ReplayMetricSummary(3, 1, 1, 0, 0, 1, 1000, 100, new BigDecimal("0.12"), "exact"),
                "exact",
                0,
                25,
                3,
                List.of(),
                List.of(),
                Map.of("rolloutPathPresent", true, "rolloutReadable", true, "rawRolloutReturned", false)
            )));

        var response = service.session("s1");

        assertThat(response).isPresent();
        assertThat(response.get().evidence()).containsEntry("rawRolloutReturned", false);
        assertThat(response.get().totalEvents()).isEqualTo(3);
    }

    @Test
    void returnsTokenUsageFromDashboard() {
        when(dashboardService.dashboard()).thenReturn(new DashboardResponse(
            2,
            3000,
            new BigDecimal("0.30"),
            new BigDecimal("0.05"),
            List.of(),
            List.of(new ModelStat("gpt-5", 2, 3000, new BigDecimal("0.30")))
        ));

        var response = service.tokenUsage();

        assertThat(response.totalSessions()).isEqualTo(2);
        assertThat(response.models()).extracting("model").containsExactly("gpt-5");
    }

    @Test
    void returnsRepositorySummaryWhenDashboardHasRepository() {
        when(dashboardService.repositoryStats()).thenReturn(List.of(new RepositoryStat("repo-a", 2, 3000, new BigDecimal("0.30"))));
        when(replayService.repositorySummary("repo-a")).thenReturn(Optional.empty());

        var response = service.repositorySummary("repo-a");

        assertThat(response).isPresent();
        assertThat(response.get().dataCompleteness()).isEqualTo("not_available");
    }

    private SessionSummary session(String id, String title, String repo, long updatedAtMs) {
        return new SessionSummary(
            id,
            title,
            "/work/" + repo,
            "git@github.com:org/" + repo + ".git",
            "main",
            "gpt-5",
            1,
            updatedAtMs,
            1000,
            new CostBreakdown(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("0.12"), BigDecimal.ZERO)
        );
    }
}
