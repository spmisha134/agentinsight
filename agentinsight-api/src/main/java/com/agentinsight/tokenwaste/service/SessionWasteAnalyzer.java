package com.agentinsight.tokenwaste.service;

import com.agentinsight.agentsessionreplay.model.ReplayTimelineEvent;
import com.agentinsight.tokenwaste.model.EvidenceQuality;
import com.agentinsight.tokenwaste.model.TokenWasteReport;
import com.agentinsight.tokenwaste.model.WasteCategory;
import com.agentinsight.tokenwaste.model.WasteCause;
import com.agentinsight.tokenwaste.model.WasteTimelineEvent;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class SessionWasteAnalyzer {
    private final EvidenceCollector evidenceCollector;
    private final WasteCategoryEngine categoryEngine;
    private final ActionPlanGenerator actionPlanGenerator;
    private final Clock clock;

    @Autowired
    public SessionWasteAnalyzer(EvidenceCollector evidenceCollector, WasteCategoryEngine categoryEngine, ActionPlanGenerator actionPlanGenerator) {
        this(evidenceCollector, categoryEngine, actionPlanGenerator, Clock.systemUTC());
    }

    SessionWasteAnalyzer(EvidenceCollector evidenceCollector, WasteCategoryEngine categoryEngine, ActionPlanGenerator actionPlanGenerator, Clock clock) {
        this.evidenceCollector = evidenceCollector;
        this.categoryEngine = categoryEngine;
        this.actionPlanGenerator = actionPlanGenerator;
        this.clock = clock;
    }

    public Optional<TokenWasteReport> analyze(String sessionId) {
        return evidenceCollector.collect(sessionId).map(this::report);
    }

    public List<WasteTimelineEvent> timeline(String sessionId) {
        return evidenceCollector.collect(sessionId)
            .map(evidence -> evidence.replay()
                .map(replay -> replay.events().stream()
                    .filter(this::isWasteRelevant)
                    .map(this::timelineEvent)
                    .toList())
                .orElse(List.of()))
            .orElse(List.of());
    }

    private TokenWasteReport report(TokenWasteEvidence evidence) {
        List<WasteCause> causes = categoryEngine.classify(evidence);
        long estimatedWaste = causes.stream().mapToLong(WasteCause::estimatedWasteTokens).sum();
        long totalTokens = Math.max(evidence.session().tokensUsed(), evidence.inputTokens() + evidence.outputTokens());
        estimatedWaste = totalTokens <= 0 ? estimatedWaste : Math.min(estimatedWaste, Math.max(0, totalTokens - 1));
        long usefulTokens = Math.max(0, totalTokens - estimatedWaste);
        return new TokenWasteReport(
            evidence.session().id(),
            totalTokens,
            evidence.inputTokens(),
            evidence.outputTokens(),
            evidence.cachedTokens(),
            usefulTokens,
            estimatedWaste,
            totalTokens <= 0 ? 0.0 : round(estimatedWaste / (double) totalTokens),
            evidenceQuality(evidence, causes),
            causes,
            actionPlanGenerator.generate(evidence, causes),
            warnings(evidence),
            Instant.now(clock)
        );
    }

    private EvidenceQuality evidenceQuality(TokenWasteEvidence evidence, List<WasteCause> causes) {
        if (evidence.session().tokensUsed() > 0 && evidence.replay().isPresent() && evidence.contextRecommendation().isPresent()) {
            return EvidenceQuality.HIGH;
        }
        if (evidence.session().tokensUsed() > 0 || causes.stream().anyMatch(cause -> cause.confidence() == EvidenceQuality.MEDIUM)) {
            return EvidenceQuality.MEDIUM;
        }
        return EvidenceQuality.LOW;
    }

    private List<String> warnings(TokenWasteEvidence evidence) {
        List<String> warnings = new ArrayList<>(evidence.warnings());
        if (evidence.contextRecommendation().isEmpty()) {
            warnings.add("190 context recommendation comparison was not available for this report.");
        }
        if (evidence.replay().isEmpty()) {
            warnings.add("170 replay mapping was not available for this report.");
        }
        warnings.add("Estimated savings are potential reductions, not guaranteed savings.");
        return warnings.stream().distinct().toList();
    }

    private boolean isWasteRelevant(ReplayTimelineEvent event) {
        return event.filePath() != null
            || "tool_call".equals(event.eventType())
            || "command".equals(event.eventType())
            || "token_usage".equals(event.eventType());
    }

    private WasteTimelineEvent timelineEvent(ReplayTimelineEvent event) {
        List<WasteCategory> categories = new ArrayList<>();
        if (event.filePath() != null) {
            categories.add(WasteCategory.CONTEXT_DRIFT);
        }
        if ("tool_call".equals(event.eventType()) || "command".equals(event.eventType())) {
            categories.add(WasteCategory.TOOL_CALL_OVERUSE);
        }
        if ("token_usage".equals(event.eventType()) && event.outputTokens() != null && event.outputTokens() > 3_000) {
            categories.add(WasteCategory.OUTPUT_OVEREXPLANATION);
        }
        return new WasteTimelineEvent(
            event.id(),
            event.sequence(),
            event.eventType(),
            event.title(),
            event.filePath(),
            event.totalTokens(),
            categories.stream().distinct().toList(),
            explanation(categories)
        );
    }

    private String explanation(List<WasteCategory> categories) {
        if (categories.contains(WasteCategory.CONTEXT_DRIFT)) {
            return "File access can contribute to context growth when it is outside the recommended baseline.";
        }
        if (categories.contains(WasteCategory.TOOL_CALL_OVERUSE)) {
            return "Tool activity is useful evidence for discovery overhead.";
        }
        return "Token usage event contributes to the waste estimate.";
    }

    private double round(double value) {
        return Math.round(value * 1_000.0) / 1_000.0;
    }
}
