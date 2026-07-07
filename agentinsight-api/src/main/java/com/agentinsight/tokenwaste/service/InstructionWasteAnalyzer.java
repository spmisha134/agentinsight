package com.agentinsight.tokenwaste.service;

import com.agentinsight.promptoptimization.model.PromptOptimizationRequest;
import com.agentinsight.promptoptimization.model.PromptSizeMode;
import com.agentinsight.promptoptimization.model.TargetAgent;
import com.agentinsight.promptoptimization.service.PromptOptimizationService;
import com.agentinsight.tokenwaste.model.Effort;
import com.agentinsight.tokenwaste.model.EvidenceItem;
import com.agentinsight.tokenwaste.model.EvidenceQuality;
import com.agentinsight.tokenwaste.model.EvidenceSource;
import com.agentinsight.tokenwaste.model.ImpactEstimate;
import com.agentinsight.tokenwaste.model.InstructionAnalysisRequest;
import com.agentinsight.tokenwaste.model.InstructionAnalysisResponse;
import com.agentinsight.tokenwaste.model.RecommendedAction;
import com.agentinsight.tokenwaste.model.Risk;
import com.agentinsight.tokenwaste.model.Severity;
import com.agentinsight.tokenwaste.model.WasteCategory;
import com.agentinsight.tokenwaste.model.WasteCause;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;

@Service
public class InstructionWasteAnalyzer {
    private final PromptOptimizationService promptOptimizationService;

    public InstructionWasteAnalyzer(PromptOptimizationService promptOptimizationService) {
        this.promptOptimizationService = promptOptimizationService;
    }

    public InstructionAnalysisResponse analyze(InstructionAnalysisRequest request) {
        String instruction = request.instruction() == null ? "" : request.instruction();
        String specPath = request.specPath() == null ? "" : request.specPath();
        List<WasteCause> issues = new ArrayList<>();
        List<String> warnings = new ArrayList<>();

        addWholeRepoIssue(instruction, issues);
        addMissingSpecIssue(instruction, specPath, issues);
        addMissingContextBoundaryIssue(instruction, issues);
        addPromptBloatIssue(instruction, issues);
        addRepeatedInstructionIssue(instruction, issues);
        addBroadTaskIssue(instruction, issues);
        addOutputIssue(instruction, issues);

        List<RecommendedAction> actions = new ArrayList<>();
        issues.forEach(issue -> actions.add(actionFor(issue, request, warnings)));
        actions.sort(Comparator.comparing((RecommendedAction action) -> action.impactEstimate().estimatedTokenSaving()).reversed());
        warnings.add("Prompt-only analysis uses static evidence only; session replay and token usage can improve confidence.");

        return new InstructionAnalysisResponse(EvidenceQuality.LOW, issues, actions, warnings);
    }

    private void addWholeRepoIssue(String instruction, List<WasteCause> issues) {
        String lower = instruction.toLowerCase(Locale.ROOT);
        if (lower.contains("entire repo") || lower.contains("whole repo") || lower.contains("read all") || lower.contains("scan repository")) {
            issues.add(staticCause(
                WasteCategory.WHOLE_REPOSITORY_LOADING,
                Severity.HIGH,
                "The instruction asks for broad repository loading before the task is scoped.",
                "whole repository wording",
                "scoped context",
                "broad context request"
            ));
        }
    }

    private void addMissingSpecIssue(String instruction, String specPath, List<WasteCause> issues) {
        String lower = instruction.toLowerCase(Locale.ROOT);
        if (specPath.isBlank() && !lower.contains("requirements") && !lower.matches("(?s).*\\b\\d{3}[-_][a-z0-9-]+.*")) {
            issues.add(staticCause(
                WasteCategory.MISSING_SPEC_REFERENCE,
                Severity.HIGH,
                "The instruction does not reference the implementation requirements.",
                "no requirements path",
                "exact requirements or issue reference",
                "missing requirements reference"
            ));
        }
    }

    private void addMissingContextBoundaryIssue(String instruction, List<WasteCause> issues) {
        String lower = instruction.toLowerCase(Locale.ROOT);
        boolean hasReadBoundary = lower.contains("read ") || lower.contains("context") || lower.contains("use ");
        boolean hasAvoidBoundary = lower.contains("avoid") || lower.contains("do not modify") || lower.contains("scoped");
        if (!hasReadBoundary || !hasAvoidBoundary) {
            issues.add(staticCause(
                WasteCategory.MISSING_CONTEXT_BOUNDARY,
                Severity.MEDIUM,
                "The instruction does not clearly state what context to read or avoid.",
                hasReadBoundary + "/" + hasAvoidBoundary,
                "read boundary and avoid boundary",
                "incomplete context boundary"
            ));
        }
    }

    private void addPromptBloatIssue(String instruction, List<WasteCause> issues) {
        int estimatedTokens = estimateTokens(instruction);
        String lower = instruction.toLowerCase(Locale.ROOT);
        if (estimatedTokens > 1_200 || lower.contains("architecture principles") || lower.contains("definition of done")) {
            issues.add(staticCause(
                WasteCategory.PROMPT_BLOAT,
                Severity.MEDIUM,
                "The instruction likely repeats stable project material that can be referenced instead.",
                estimatedTokens + " estimated prompt tokens",
                "short prompt plus requirements reference",
                "avoidable repeated text"
            ));
        }
    }

    private void addRepeatedInstructionIssue(String instruction, List<WasteCause> issues) {
        String lower = instruction.toLowerCase(Locale.ROOT);
        int repeatedMarkers = count(lower, "never modify") + count(lower, "spec driven") + count(lower, "acceptance criteria") + count(lower, "definition of done");
        if (repeatedMarkers >= 3) {
            issues.add(staticCause(
                WasteCategory.REPEATED_INSTRUCTIONS,
                Severity.MEDIUM,
                "The instruction appears to repeat stable governance rules.",
                repeatedMarkers + " repeated rule markers",
                "0 repeated blocks",
                "repeated stable instructions"
            ));
        }
    }

    private void addBroadTaskIssue(String instruction, List<WasteCause> issues) {
        String lower = instruction.toLowerCase(Locale.ROOT);
        int deliverables = count(lower, " and ") + count(lower, ",") + count(lower, "also ");
        if (deliverables >= 8 || lower.contains("everything") || lower.contains("all remaining")) {
            issues.add(staticCause(
                WasteCategory.OVERLY_BROAD_TASK,
                Severity.MEDIUM,
                "The instruction combines many possible deliverables into one task.",
                deliverables + " scope markers",
                "one implementation slice",
                "broad task scope"
            ));
        }
    }

    private void addOutputIssue(String instruction, List<WasteCause> issues) {
        String lower = instruction.toLowerCase(Locale.ROOT);
        if (lower.contains("explain in detail") || lower.contains("full explanation") || lower.contains("very detailed")) {
            issues.add(staticCause(
                WasteCategory.OUTPUT_OVEREXPLANATION,
                Severity.LOW,
                "The instruction requests detailed output that may be unnecessary for implementation work.",
                "verbose output requested",
                "concise summary",
                "likely extra output tokens"
            ));
        }
    }

    private WasteCause staticCause(WasteCategory category, Severity severity, String explanation, String observed, String baseline, String delta) {
        long estimatedTokens = switch (severity) {
            case CRITICAL -> 8_000;
            case HIGH -> 5_000;
            case MEDIUM -> 2_000;
            case LOW -> 750;
        };
        EvidenceItem item = new EvidenceItem(
            category.name().toLowerCase(Locale.ROOT) + "-static",
            EvidenceSource.STATIC_ANALYSIS,
            category,
            observed,
            baseline,
            delta,
            "prompt heuristic",
            EvidenceQuality.LOW,
            explanation,
            null,
            null
        );
        return new WasteCause(category, severity, estimatedTokens, BigDecimal.ZERO, explanation, List.of(item), EvidenceQuality.LOW);
    }

    private RecommendedAction actionFor(WasteCause issue, InstructionAnalysisRequest request, List<String> warnings) {
        String optimizedPrompt = optimizedPrompt(request, warnings);
        return new RecommendedAction(
            "action-" + issue.type().name().toLowerCase(Locale.ROOT),
            titleFor(issue.type()),
            descriptionFor(issue.type()),
            issue.type(),
            issue.evidenceItems(),
            new ImpactEstimate(issue.estimatedWasteTokens(), BigDecimal.ZERO, issue.estimatedWasteTokens() / 100.0, EvidenceQuality.LOW, "Prompt-only estimated potential reduction based on static issue severity."),
            effortFor(issue.type()),
            Risk.LOW,
            EvidenceQuality.LOW,
            beforeExample(issue.type()),
            optimizedPrompt.isBlank() ? afterExample(issue.type(), request) : optimizedPrompt,
            verificationFor(issue.type())
        );
    }

    private String optimizedPrompt(InstructionAnalysisRequest request, List<String> warnings) {
        try {
            var response = promptOptimizationService.generate(new PromptOptimizationRequest(
                request.instruction(),
                request.specPath(),
                null,
                targetAgent(request.targetAgent()),
                PromptSizeMode.BALANCED
            ));
            return response.prompt();
        } catch (RuntimeException ex) {
            warnings.add("Prompt optimization integration is unavailable: " + ex.getMessage());
            return "";
        }
    }

    private TargetAgent targetAgent(String value) {
        if (value == null || value.isBlank()) {
            return TargetAgent.GENERIC;
        }
        try {
            return TargetAgent.valueOf(value.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return TargetAgent.GENERIC;
        }
    }

    private String titleFor(WasteCategory category) {
        return switch (category) {
            case MISSING_SPEC_REFERENCE -> "Add the exact requirements reference";
            case WHOLE_REPOSITORY_LOADING -> "Avoid broad repository loading";
            case PROMPT_BLOAT, REPEATED_INSTRUCTIONS -> "Reference stable instructions instead of pasting them";
            case MISSING_CONTEXT_BOUNDARY -> "Add explicit read and avoid boundaries";
            case OVERLY_BROAD_TASK -> "Split the task into a scoped slice";
            case OUTPUT_OVEREXPLANATION -> "Ask for a concise implementation summary";
            default -> "Constrain the task prompt";
        };
    }

    private String descriptionFor(WasteCategory category) {
        return switch (category) {
            case MISSING_SPEC_REFERENCE -> "Reference the implementation requirements directly so discovery can start from documented context.";
            case WHOLE_REPOSITORY_LOADING -> "Ask the agent to read only the requirements and relevant recommended files unless more evidence is needed.";
            case PROMPT_BLOAT, REPEATED_INSTRUCTIONS -> "Keep stable rules in AGENTS.md, GEMINI.md, or documentation and reference those files.";
            case MISSING_CONTEXT_BOUNDARY -> "State which files or directories to inspect and which unrelated modules to avoid.";
            case OVERLY_BROAD_TASK -> "Reduce the prompt to one implementation slice with explicit validation.";
            case OUTPUT_OVEREXPLANATION -> "Request a short change summary and test result rather than a full walkthrough.";
            default -> "Use a narrower prompt with measurable validation.";
        };
    }

    private String beforeExample(WasteCategory category) {
        return category == WasteCategory.MISSING_SPEC_REFERENCE ? "Implement token waste advisor." : "Read the whole repo and implement everything.";
    }

    private String afterExample(WasteCategory category, InstructionAnalysisRequest request) {
        String requirement = request.specPath() == null || request.specPath().isBlank() ? "docs/token-waste-advisor/requirements.md" : request.specPath();
        return "Read AGENTS.md and " + requirement + ". Implement only this requirement, keep changes scoped, and validate with focused tests.";
    }

    private String verificationFor(WasteCategory category) {
        return switch (category) {
            case MISSING_SPEC_REFERENCE -> "Replay should show fewer discovery reads before implementation.";
            case WHOLE_REPOSITORY_LOADING, MISSING_CONTEXT_BOUNDARY, CONTEXT_DRIFT -> "Compare loaded files with 190 recommended context.";
            case PROMPT_BLOAT, REPEATED_INSTRUCTIONS -> "Prompt token estimate should drop while preserving acceptance criteria.";
            case OUTPUT_OVEREXPLANATION -> "Output tokens should reduce without losing required implementation summary.";
            default -> "Run the same task and compare token usage plus evidence quality.";
        };
    }

    private Effort effortFor(WasteCategory category) {
        return switch (category) {
            case OVERLY_BROAD_TASK -> Effort.MEDIUM;
            default -> Effort.LOW;
        };
    }

    private int estimateTokens(String value) {
        return value == null ? 0 : Math.max(1, value.length() / 4);
    }

    private int count(String value, String pattern) {
        int count = 0;
        int index = value.indexOf(pattern);
        while (index >= 0) {
            count++;
            index = value.indexOf(pattern, index + pattern.length());
        }
        return count;
    }
}
