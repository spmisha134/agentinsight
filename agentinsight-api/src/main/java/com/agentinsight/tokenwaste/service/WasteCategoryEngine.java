package com.agentinsight.tokenwaste.service;

import com.agentinsight.agentsessionreplay.model.ReplaySession;
import com.agentinsight.contextrecommendation.model.ContextRecommendationResponse;
import com.agentinsight.tokenwaste.model.EvidenceItem;
import com.agentinsight.tokenwaste.model.EvidenceQuality;
import com.agentinsight.tokenwaste.model.EvidenceSource;
import com.agentinsight.tokenwaste.model.Severity;
import com.agentinsight.tokenwaste.model.WasteCategory;
import com.agentinsight.tokenwaste.model.WasteCause;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.stereotype.Service;

@Service
public class WasteCategoryEngine {
    private static final int ESTIMATED_TOKENS_PER_FILE = 550;
    private static final int EXPECTED_SUMMARY_OUTPUT_TOKENS = 1_500;

    private final ImpactEstimator impactEstimator;

    public WasteCategoryEngine(ImpactEstimator impactEstimator) {
        this.impactEstimator = impactEstimator;
    }

    public List<WasteCause> classify(TokenWasteEvidence evidence) {
        List<WasteCause> causes = new ArrayList<>();
        long totalTokens = totalTokens(evidence);
        List<String> recommendedPaths = evidence.contextRecommendation()
            .map(ContextRecommendationResponse::recommendedItems)
            .orElse(List.of())
            .stream()
            .map(item -> item.path())
            .toList();

        int loadedCount = evidence.loadedPaths().size();
        int recommendedCount = recommendedPaths.size();
        int extraCount = extraPaths(evidence.loadedPaths(), recommendedPaths).size();

        if (loadedCount >= 30 && (recommendedCount == 0 || loadedCount > recommendedCount * 3)) {
            long estimatedTokens = estimatedContextTokens(extraCount > 0 ? extraCount : loadedCount / 2, totalTokens);
            causes.add(cause(
                WasteCategory.WHOLE_REPOSITORY_LOADING,
                severity(estimatedTokens, totalTokens),
                estimatedTokens,
                evidence,
                EvidenceSource.CONTEXT_RECOMMENDATION,
                evidenceQuality(evidence),
                "The session loaded a broad file set that is larger than the recommended task context.",
                String.valueOf(loadedCount),
                recommendedCount == 0 ? "not available" : String.valueOf(recommendedCount),
                recommendedCount == 0 ? "broad file loading detected" : String.valueOf(extraCount),
                "files",
                null,
                null
            ));
        }

        if (recommendedCount > 0 && extraCount >= 5) {
            long estimatedTokens = estimatedContextTokens(extraCount, totalTokens);
            causes.add(cause(
                WasteCategory.CONTEXT_DRIFT,
                severity(estimatedTokens, totalTokens),
                estimatedTokens,
                evidence,
                EvidenceSource.CONTEXT_RECOMMENDATION,
                EvidenceQuality.HIGH,
                "Loaded context exceeded the 190 recommended context baseline.",
                String.valueOf(loadedCount),
                String.valueOf(recommendedCount),
                String.valueOf(extraCount),
                "files",
                firstExtraPath(evidence.loadedPaths(), recommendedPaths),
                null
            ));
        }

        if (hasUnrelatedFiles(evidence.promptText(), evidence.loadedPaths())) {
            long estimatedTokens = estimatedContextTokens(unrelatedCount(evidence.promptText(), evidence.loadedPaths()), totalTokens);
            causes.add(cause(
                WasteCategory.UNRELATED_CONTEXT,
                severity(estimatedTokens, totalTokens),
                estimatedTokens,
                evidence,
                EvidenceSource.SESSION_REPLAY,
                evidence.replay().isPresent() ? EvidenceQuality.MEDIUM : EvidenceQuality.LOW,
                "The task wording and loaded files suggest unrelated application areas were loaded.",
                String.valueOf(unrelatedCount(evidence.promptText(), evidence.loadedPaths())),
                "0",
                String.valueOf(unrelatedCount(evidence.promptText(), evidence.loadedPaths())),
                "files",
                firstUnrelatedPath(evidence.promptText(), evidence.loadedPaths()),
                null
            ));
        }

        if (!evidence.repeatedPaths().isEmpty()) {
            long estimatedTokens = estimatedContextTokens(evidence.repeatedPaths().size(), totalTokens);
            causes.add(cause(
                WasteCategory.REDUNDANT_FILE_LOADING,
                severity(estimatedTokens, totalTokens),
                estimatedTokens,
                evidence,
                EvidenceSource.SESSION_REPLAY,
                EvidenceQuality.MEDIUM,
                "Some files were loaded repeatedly in the replay timeline.",
                String.valueOf(evidence.repeatedPaths().size()),
                "0",
                String.valueOf(evidence.repeatedPaths().size()),
                "files",
                evidence.repeatedPaths().getFirst(),
                null
            ));
        }

        evidence.replay().map(ReplaySession::metrics).ifPresent(metrics -> {
            if (metrics.toolEvents() >= 30) {
                long estimatedTokens = Math.min(totalTokens / 5, metrics.toolEvents() * 180L);
                causes.add(cause(
                    WasteCategory.TOOL_CALL_OVERUSE,
                    severity(estimatedTokens, totalTokens),
                    estimatedTokens,
                    evidence,
                    EvidenceSource.TOOL_CALLS,
                    EvidenceQuality.MEDIUM,
                    "The replay contains a high number of tool calls before or during the task.",
                    String.valueOf(metrics.toolEvents()),
                    "under 30",
                    String.valueOf(metrics.toolEvents() - 30),
                    "tool calls",
                    null,
                    null
                ));
            }
        });

        if (evidence.inputTokens() > 0 && evidence.cachedTokens() > 0) {
            double cacheRatio = evidence.cachedTokens() / (double) evidence.inputTokens();
            if (cacheRatio < 0.15 && evidence.inputTokens() > 5_000) {
                long estimatedTokens = Math.min(evidence.inputTokens() - evidence.cachedTokens(), evidence.inputTokens() / 4);
                causes.add(cause(
                    WasteCategory.CACHE_INEFFICIENCY,
                    severity(estimatedTokens, totalTokens),
                    estimatedTokens,
                    evidence,
                    EvidenceSource.CACHE_METADATA,
                    EvidenceQuality.MEDIUM,
                    "Cache metadata shows low cached input reuse for a sizeable prompt.",
                    percent(cacheRatio),
                    "15% or higher",
                    "low cache reuse",
                    "ratio",
                    null,
                    null
                ));
            }
        }

        if (evidence.outputTokens() > EXPECTED_SUMMARY_OUTPUT_TOKENS * 2L && evidence.outputTokens() > evidence.inputTokens()) {
            long estimatedTokens = Math.min(evidence.outputTokens() - EXPECTED_SUMMARY_OUTPUT_TOKENS, totalTokens / 4);
            causes.add(cause(
                WasteCategory.OUTPUT_OVEREXPLANATION,
                severity(estimatedTokens, totalTokens),
                estimatedTokens,
                evidence,
                EvidenceSource.TOKEN_USAGE,
                EvidenceQuality.MEDIUM,
                "Output tokens are high relative to concise implementation summaries.",
                String.valueOf(evidence.outputTokens()),
                String.valueOf(EXPECTED_SUMMARY_OUTPUT_TOKENS),
                String.valueOf(Math.max(0, evidence.outputTokens() - EXPECTED_SUMMARY_OUTPUT_TOKENS)),
                "tokens",
                null,
                null
            ));
        }

        return causes.stream()
            .filter(cause -> !cause.evidenceItems().isEmpty())
            .sorted(Comparator.comparingLong(WasteCause::estimatedWasteTokens).reversed())
            .limit(6)
            .toList();
    }

    WasteCause cause(
        WasteCategory category,
        Severity severity,
        long tokens,
        TokenWasteEvidence evidence,
        EvidenceSource source,
        EvidenceQuality quality,
        String explanation,
        String observed,
        String baseline,
        String delta,
        String unit,
        String relatedPath,
        String relatedStepId
    ) {
        EvidenceItem item = new EvidenceItem(
            category.name().toLowerCase(Locale.ROOT) + "-evidence",
            source,
            category,
            observed,
            baseline,
            delta,
            unit,
            quality,
            explanation,
            relatedPath,
            relatedStepId
        );
        return new WasteCause(
            category,
            severity,
            tokens,
            impactEstimator.proportionalCost(evidence.session().cost().totalCost(), tokens, totalTokens(evidence)),
            explanation,
            List.of(item),
            quality
        );
    }

    private EvidenceQuality evidenceQuality(TokenWasteEvidence evidence) {
        if (evidence.session().tokensUsed() > 0 && evidence.replay().isPresent() && evidence.contextRecommendation().isPresent()) {
            return EvidenceQuality.HIGH;
        }
        if (evidence.session().tokensUsed() > 0 && (evidence.replay().isPresent() || !evidence.promptText().isBlank())) {
            return EvidenceQuality.MEDIUM;
        }
        return EvidenceQuality.LOW;
    }

    private long estimatedContextTokens(int fileCount, long totalTokens) {
        long estimate = Math.max(0, fileCount) * (long) ESTIMATED_TOKENS_PER_FILE;
        if (totalTokens <= 0) {
            return estimate;
        }
        return Math.min(estimate, Math.max(1, totalTokens / 2));
    }

    private long totalTokens(TokenWasteEvidence evidence) {
        return Math.max(evidence.session().tokensUsed(), evidence.inputTokens() + evidence.outputTokens());
    }

    private Severity severity(long estimatedTokens, long totalTokens) {
        if (totalTokens > 0 && estimatedTokens >= totalTokens * 0.35) {
            return Severity.CRITICAL;
        }
        if (estimatedTokens >= 10_000 || (totalTokens > 0 && estimatedTokens >= totalTokens * 0.2)) {
            return Severity.HIGH;
        }
        if (estimatedTokens >= 2_000) {
            return Severity.MEDIUM;
        }
        return Severity.LOW;
    }

    private List<String> extraPaths(List<String> loadedPaths, List<String> recommendedPaths) {
        Set<String> recommended = Set.copyOf(recommendedPaths);
        return loadedPaths.stream()
            .filter(path -> !recommended.contains(path))
            .toList();
    }

    private String firstExtraPath(List<String> loadedPaths, List<String> recommendedPaths) {
        return extraPaths(loadedPaths, recommendedPaths).stream().findFirst().orElse(null);
    }

    private boolean hasUnrelatedFiles(String prompt, List<String> loadedPaths) {
        return unrelatedCount(prompt, loadedPaths) > 0;
    }

    private int unrelatedCount(String prompt, List<String> loadedPaths) {
        String lower = prompt == null ? "" : prompt.toLowerCase(Locale.ROOT);
        boolean backendTask = lower.contains("backend") || lower.contains("api") || lower.contains("service") || lower.contains("controller");
        boolean frontendTask = lower.contains("frontend") || lower.contains("ui") || lower.contains("react") || lower.contains("screen");
        return (int) loadedPaths.stream()
            .filter(path -> (backendTask && isFrontendPath(path)) || (frontendTask && isBackendPath(path)))
            .count();
    }

    private String firstUnrelatedPath(String prompt, List<String> loadedPaths) {
        String lower = prompt == null ? "" : prompt.toLowerCase(Locale.ROOT);
        boolean backendTask = lower.contains("backend") || lower.contains("api") || lower.contains("service") || lower.contains("controller");
        boolean frontendTask = lower.contains("frontend") || lower.contains("ui") || lower.contains("react") || lower.contains("screen");
        return loadedPaths.stream()
            .filter(path -> (backendTask && isFrontendPath(path)) || (frontendTask && isBackendPath(path)))
            .findFirst()
            .orElse(null);
    }

    private boolean isFrontendPath(String path) {
        return path.contains("agentinsight-ui") || path.contains("/frontend/") || path.contains("/src/app/") || path.endsWith(".tsx") || path.endsWith(".css");
    }

    private boolean isBackendPath(String path) {
        return path.contains("agentinsight-api") || path.contains("/backend/") || path.endsWith(".java") || path.endsWith(".kt");
    }

    private String percent(double value) {
        return Math.round(value * 1_000.0) / 10.0 + "%";
    }
}
