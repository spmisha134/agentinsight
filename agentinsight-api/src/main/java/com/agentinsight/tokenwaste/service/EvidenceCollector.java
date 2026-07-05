package com.agentinsight.tokenwaste.service;

import com.agentinsight.agentsessionreplay.model.ReplaySession;
import com.agentinsight.agentsessionreplay.model.ReplayTimelineEvent;
import com.agentinsight.agentsessionreplay.service.AgentSessionReplayService;
import com.agentinsight.agentsessionreplay.service.ReplayRedactionOptions;
import com.agentinsight.contextrecommendation.model.ContextRecommendationResponse;
import com.agentinsight.contextrecommendation.service.ContextRecommendationRequest;
import com.agentinsight.contextrecommendation.service.ContextRecommendationService;
import com.agentinsight.dashboard.service.DashboardService;
import com.agentinsight.session.model.SessionSummary;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class EvidenceCollector {
    private final DashboardService dashboardService;
    private final AgentSessionReplayService replayService;
    private final ContextRecommendationService contextRecommendationService;

    public EvidenceCollector(
        DashboardService dashboardService,
        AgentSessionReplayService replayService,
        ContextRecommendationService contextRecommendationService
    ) {
        this.dashboardService = dashboardService;
        this.replayService = replayService;
        this.contextRecommendationService = contextRecommendationService;
    }

    public Optional<TokenWasteEvidence> collect(String sessionId) {
        Optional<SessionSummary> summary = dashboardService.sessions().stream()
            .filter(session -> session.id().equals(sessionId))
            .findFirst();
        if (summary.isEmpty()) {
            return Optional.empty();
        }

        List<String> warnings = new ArrayList<>();
        Optional<ReplaySession> replay = replayService.session(sessionId, 0, 200, null, ReplayRedactionOptions.defaults());
        if (replay.isEmpty()) {
            warnings.add("Session replay data is unavailable. Timeline proof is omitted.");
        }

        List<ReplayTimelineEvent> events = replay.map(ReplaySession::events).orElse(List.of());
        List<String> loadedPaths = loadedPaths(events);
        List<String> repeatedPaths = repeatedPaths(events);
        String promptText = promptText(events);
        long inputTokens = latest(events, ReplayTimelineEvent::inputTokens);
        long outputTokens = latest(events, ReplayTimelineEvent::outputTokens);
        long cachedTokens = Math.max(replay.map(value -> value.metrics().cachedInputTokens()).orElse(0L), latest(events, ReplayTimelineEvent::cachedInputTokens));

        Optional<ContextRecommendationResponse> recommendation = contextRecommendation(summary.get(), promptText, warnings);
        return Optional.of(new TokenWasteEvidence(
            summary.get(),
            replay,
            recommendation,
            promptText,
            loadedPaths,
            repeatedPaths,
            inputTokens,
            outputTokens,
            cachedTokens,
            warnings
        ));
    }

    private Optional<ContextRecommendationResponse> contextRecommendation(SessionSummary summary, String promptText, List<String> warnings) {
        try {
            String task = firstNonBlank(promptText, summary.title(), "");
            return Optional.of(contextRecommendationService.recommendations(new ContextRecommendationRequest(repositoryId(summary), task, null, 25)));
        } catch (RuntimeException ex) {
            warnings.add("Context recommendation baseline is unavailable: " + ex.getMessage());
            return Optional.empty();
        }
    }

    private List<String> loadedPaths(List<ReplayTimelineEvent> events) {
        return events.stream()
            .map(ReplayTimelineEvent::filePath)
            .filter(value -> value != null && !value.isBlank())
            .distinct()
            .toList();
    }

    private List<String> repeatedPaths(List<ReplayTimelineEvent> events) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        events.stream()
            .map(ReplayTimelineEvent::filePath)
            .filter(value -> value != null && !value.isBlank())
            .forEach(path -> counts.merge(path, 1, Integer::sum));
        return counts.entrySet().stream()
            .filter(entry -> entry.getValue() > 1)
            .map(Map.Entry::getKey)
            .toList();
    }

    private String promptText(List<ReplayTimelineEvent> events) {
        return events.stream()
            .filter(event -> "user_message".equals(event.eventType()))
            .map(ReplayTimelineEvent::contentPreview)
            .filter(value -> value != null && !value.isBlank())
            .reduce("", (left, right) -> left.isBlank() ? right : left + "\n\n" + right);
    }

    private long latest(List<ReplayTimelineEvent> events, java.util.function.Function<ReplayTimelineEvent, Long> mapper) {
        return events.stream()
            .map(mapper)
            .filter(value -> value != null && value > 0)
            .mapToLong(Long::longValue)
            .max()
            .orElse(0L);
    }

    private String repositoryId(SessionSummary summary) {
        if (summary.repositoryUrl() != null && !summary.repositoryUrl().isBlank()) {
            return summary.repositoryUrl().replace("git@github.com:", "github.com/").replace(".git", "");
        }
        if (summary.cwd() == null || summary.cwd().isBlank()) {
            return "unknown";
        }
        return java.nio.file.Path.of(summary.cwd()).getFileName().toString();
    }

    private String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return "";
    }
}
