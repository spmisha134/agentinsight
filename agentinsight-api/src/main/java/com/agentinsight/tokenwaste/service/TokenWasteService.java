package com.agentinsight.tokenwaste.service;

import com.agentinsight.dashboard.service.DashboardService;
import com.agentinsight.session.model.SessionSummary;
import com.agentinsight.tokenwaste.model.InstructionAnalysisRequest;
import com.agentinsight.tokenwaste.model.InstructionAnalysisResponse;
import com.agentinsight.tokenwaste.model.Effort;
import com.agentinsight.tokenwaste.model.EvidenceItem;
import com.agentinsight.tokenwaste.model.EvidenceQuality;
import com.agentinsight.tokenwaste.model.EvidenceSource;
import com.agentinsight.tokenwaste.model.ImpactEstimate;
import com.agentinsight.tokenwaste.model.RecommendedAction;
import com.agentinsight.tokenwaste.model.Risk;
import com.agentinsight.tokenwaste.model.Severity;
import com.agentinsight.tokenwaste.model.TokenWasteOverview;
import com.agentinsight.tokenwaste.model.TokenWasteReport;
import com.agentinsight.tokenwaste.model.TopWasteCause;
import com.agentinsight.tokenwaste.model.WasteCategory;
import com.agentinsight.tokenwaste.model.WasteCause;
import com.agentinsight.tokenwaste.model.WasteTimelineEvent;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Locale;
import org.springframework.stereotype.Service;

@Service
public class TokenWasteService {
    private static final int OVERVIEW_SESSION_LIMIT = 25;

    private final DashboardService dashboardService;
    private final SessionWasteAnalyzer sessionWasteAnalyzer;
    private final InstructionWasteAnalyzer instructionWasteAnalyzer;

    public TokenWasteService(
        DashboardService dashboardService,
        SessionWasteAnalyzer sessionWasteAnalyzer,
        InstructionWasteAnalyzer instructionWasteAnalyzer
    ) {
        this.dashboardService = dashboardService;
        this.sessionWasteAnalyzer = sessionWasteAnalyzer;
        this.instructionWasteAnalyzer = instructionWasteAnalyzer;
    }

    public TokenWasteOverview overview() {
        List<WasteCause> causes = recentAggregateCauses();
        List<SessionSummary> sessions = recentSessions();
        int sessionsAnalyzed = sessions.size();
        long wasteTokens = causes.stream().mapToLong(WasteCause::estimatedWasteTokens).sum();
        BigDecimal savings = causes.stream().map(WasteCause::estimatedCostImpact).reduce(BigDecimal.ZERO, BigDecimal::add);
        long totalTokens = sessions.stream().mapToLong(SessionSummary::tokensUsed).sum();
        double averageWasteRatio = totalTokens <= 0 ? 0.0 : wasteTokens / (double) totalTokens;
        int highWasteSessions = (int) causes.stream().filter(cause -> cause.severity() == Severity.HIGH || cause.severity() == Severity.CRITICAL).count();
        int cacheWarnings = (int) causes.stream().filter(cause -> cause.type() == WasteCategory.CACHE_INEFFICIENCY).count();
        return new TokenWasteOverview(
            sessionsAnalyzed,
            wasteTokens,
            savings,
            Math.round(averageWasteRatio * 1_000.0) / 1_000.0,
            highWasteSessions,
            cacheWarnings,
            aggregateCauses(causes)
        );
    }

    public Optional<TokenWasteReport> sessionReport(String sessionId) {
        return sessionWasteAnalyzer.analyze(sessionId);
    }

    public InstructionAnalysisResponse analyzeInstruction(InstructionAnalysisRequest request) {
        return instructionWasteAnalyzer.analyze(request);
    }

    public List<TopWasteCause> topCauses() {
        return aggregateCauses(recentAggregateCauses());
    }

    public List<RecommendedAction> recommendations() {
        return topCauses().stream()
            .map(this::aggregateAction)
            .sorted(Comparator.comparing((RecommendedAction action) -> action.impactEstimate().estimatedTokenSaving()).reversed())
            .limit(20)
            .toList();
    }

    public List<WasteTimelineEvent> timeline(String sessionId) {
        return sessionWasteAnalyzer.timeline(sessionId);
    }

    public Optional<String> exportMarkdown(String sessionId) {
        return sessionReport(sessionId).map(this::markdown);
    }

    private List<SessionSummary> recentSessions() {
        return dashboardService.sessions().stream()
            .sorted(Comparator.comparingLong(SessionSummary::updatedAtMs).reversed())
            .limit(OVERVIEW_SESSION_LIMIT)
            .toList();
    }

    private List<WasteCause> recentAggregateCauses() {
        return recentSessions().stream()
            .map(this::quickCause)
            .flatMap(Optional::stream)
            .toList();
    }

    private Optional<WasteCause> quickCause(SessionSummary session) {
        if (session.tokensUsed() <= 0) {
            return Optional.empty();
        }
        WasteCategory category = session.tokensUsed() >= 50_000 ? WasteCategory.OVERLY_BROAD_TASK : WasteCategory.TOOL_CALL_OVERUSE;
        long estimatedTokens = Math.max(500, Math.round(session.tokensUsed() * 0.12));
        BigDecimal estimatedCost = session.cost().totalCost() == null
            ? BigDecimal.ZERO
            : session.cost().totalCost().multiply(BigDecimal.valueOf(0.12));
        EvidenceItem evidence = new EvidenceItem(
            "aggregate-token-usage-" + session.id(),
            EvidenceSource.TOKEN_USAGE,
            category,
            String.valueOf(session.tokensUsed()),
            "recent session token budget",
            String.valueOf(estimatedTokens),
            "tokens",
            EvidenceQuality.LOW,
            "Aggregate endpoints use token counters only; open a session report for replay and context proof.",
            null,
            null
        );
        return Optional.of(new WasteCause(
            category,
            session.tokensUsed() >= 50_000 ? Severity.HIGH : Severity.MEDIUM,
            estimatedTokens,
            estimatedCost,
            "Recent session token volume suggests likely discovery or scope overhead.",
            List.of(evidence),
            EvidenceQuality.LOW
        ));
    }

    private List<TopWasteCause> aggregateCauses(List<WasteCause> causes) {
        Map<WasteCategory, List<WasteCause>> grouped = new EnumMap<>(WasteCategory.class);
        causes.forEach(cause -> grouped.computeIfAbsent(cause.type(), ignored -> new ArrayList<>()).add(cause));
        return grouped.entrySet().stream()
            .map(entry -> {
                long tokens = entry.getValue().stream().mapToLong(WasteCause::estimatedWasteTokens).sum();
                BigDecimal cost = entry.getValue().stream().map(WasteCause::estimatedCostImpact).reduce(BigDecimal.ZERO, BigDecimal::add);
                return new TopWasteCause(entry.getKey(), tokens, cost, entry.getValue().size(), recommendedFix(entry.getKey()));
            })
            .sorted(Comparator.comparingLong(TopWasteCause::estimatedWasteTokens).reversed())
            .limit(10)
            .toList();
    }

    private RecommendedAction aggregateAction(TopWasteCause cause) {
        EvidenceItem evidence = new EvidenceItem(
            "aggregate-" + cause.type().name().toLowerCase(Locale.ROOT),
            EvidenceSource.TOKEN_USAGE,
            cause.type(),
            String.valueOf(cause.estimatedWasteTokens()),
            "recent session baseline",
            String.valueOf(cause.estimatedWasteTokens()),
            "tokens",
            EvidenceQuality.LOW,
            "Aggregate recommendation is based on recent session token counters. Open a session report for detailed proof.",
            null,
            null
        );
        return new RecommendedAction(
            "aggregate-" + cause.type().name().toLowerCase(Locale.ROOT),
            recommendedFix(cause.type()),
            cause.recommendedFix(),
            cause.type(),
            List.of(evidence),
            new ImpactEstimate(cause.estimatedWasteTokens(), cause.estimatedCostImpact(), 12.0, EvidenceQuality.LOW, "Aggregate estimate from session token volume only."),
            Effort.LOW,
            Risk.LOW,
            EvidenceQuality.LOW,
            "Start broad and discover the task context.",
            "Reference the exact requirements path and use recommended files before expanding context.",
            "Open a detailed session report to compare replay evidence before and after the prompt change."
        );
    }

    private String recommendedFix(WasteCategory category) {
        return switch (category) {
            case WHOLE_REPOSITORY_LOADING, CONTEXT_DRIFT -> "Use 190 recommended context before expanding file reads.";
            case UNRELATED_CONTEXT -> "Add task-layer boundaries and avoid unrelated modules.";
            case PROMPT_BLOAT, REPEATED_INSTRUCTIONS -> "Reference stable rules instead of pasting them.";
            case MISSING_SPEC_REFERENCE -> "Include the exact requirements path.";
            case CACHE_INEFFICIENCY -> "Keep stable prompt/context prefixes.";
            case REDUNDANT_FILE_LOADING -> "Avoid repeated reads for unchanged files.";
            case OUTPUT_OVEREXPLANATION -> "Ask for concise summaries.";
            case TOOL_CALL_OVERUSE -> "Provide exact files and validation commands.";
            case OVERLY_BROAD_TASK -> "Split broad work into implementation slices.";
            case MISSING_CONTEXT_BOUNDARY -> "State read and avoid boundaries.";
        };
    }

    private String markdown(TokenWasteReport report) {
        StringBuilder builder = new StringBuilder();
        builder.append("# Token Waste Report\n\n");
        builder.append("- Session: ").append(report.sessionId()).append('\n');
        builder.append("- Total tokens: ").append(report.totalTokens()).append('\n');
        builder.append("- Estimated waste tokens: ").append(report.estimatedWasteTokens()).append('\n');
        builder.append("- Waste ratio: ").append(Math.round(report.wasteRatio() * 1_000.0) / 10.0).append("%\n");
        builder.append("- Evidence quality: ").append(report.evidenceQuality()).append("\n\n");
        builder.append("## Why This Cost Was High\n\n");
        for (WasteCause cause : report.topCauses()) {
            builder.append("- ").append(cause.type()).append(": ").append(cause.explanation())
                .append(" Estimated impact: ").append(cause.estimatedWasteTokens()).append(" tokens.\n");
        }
        builder.append("\n## Recommended Actions\n\n");
        for (RecommendedAction action : report.recommendations()) {
            builder.append("- ").append(action.title()).append(": ").append(action.description())
                .append(" Potential saving: ").append(action.impactEstimate().estimatedTokenSaving()).append(" tokens. ")
                .append("Verification: ").append(action.verification()).append('\n');
        }
        if (!report.warnings().isEmpty()) {
            builder.append("\n## Warnings\n\n");
            report.warnings().forEach(warning -> builder.append("- ").append(warning).append('\n'));
        }
        return builder.toString();
    }
}
