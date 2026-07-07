package com.agentinsight.tokenwaste.service;

import com.agentinsight.promptoptimization.model.PromptOptimizationRequest;
import com.agentinsight.promptoptimization.model.PromptSizeMode;
import com.agentinsight.promptoptimization.model.TargetAgent;
import com.agentinsight.promptoptimization.service.PromptOptimizationService;
import com.agentinsight.tokenwaste.model.Effort;
import com.agentinsight.tokenwaste.model.ImpactEstimate;
import com.agentinsight.tokenwaste.model.RecommendedAction;
import com.agentinsight.tokenwaste.model.Risk;
import com.agentinsight.tokenwaste.model.WasteCategory;
import com.agentinsight.tokenwaste.model.WasteCause;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;

@Service
public class ActionPlanGenerator {
    private final ImpactEstimator impactEstimator;
    private final PromptOptimizationService promptOptimizationService;

    public ActionPlanGenerator(ImpactEstimator impactEstimator, PromptOptimizationService promptOptimizationService) {
        this.impactEstimator = impactEstimator;
        this.promptOptimizationService = promptOptimizationService;
    }

    public List<RecommendedAction> generate(TokenWasteEvidence evidence, List<WasteCause> causes) {
        long totalTokens = Math.max(evidence.session().tokensUsed(), evidence.inputTokens() + evidence.outputTokens());
        return causes.stream()
            .map(cause -> action(evidence, cause, impactEstimator.forCause(cause, totalTokens)))
            .sorted(Comparator
                .comparing((RecommendedAction action) -> action.impactEstimate().estimatedTokenSaving()).reversed()
                .thenComparing(action -> action.effort().ordinal())
                .thenComparing(action -> action.risk().ordinal()))
            .toList();
    }

    private RecommendedAction action(TokenWasteEvidence evidence, WasteCause cause, ImpactEstimate impact) {
        String optimized = optimizedPrompt(evidence);
        return new RecommendedAction(
            "session-" + cause.type().name().toLowerCase(Locale.ROOT),
            title(cause.type()),
            description(cause.type()),
            cause.type(),
            cause.evidenceItems(),
            impact,
            effort(cause.type()),
            risk(cause.type()),
            cause.confidence(),
            beforeExample(cause.type()),
            optimized.isBlank() ? afterExample(cause.type()) : optimized,
            verification(cause.type())
        );
    }

    private String optimizedPrompt(TokenWasteEvidence evidence) {
        if (evidence.promptText().isBlank()) {
            return "";
        }
        try {
            return promptOptimizationService.generate(new PromptOptimizationRequest(
                evidence.promptText(),
                null,
                repositoryId(evidence),
                TargetAgent.CODEX,
                PromptSizeMode.BALANCED
            )).prompt();
        } catch (RuntimeException ex) {
            return "";
        }
    }

    private String repositoryId(TokenWasteEvidence evidence) {
        if (evidence.session().repositoryUrl() != null && !evidence.session().repositoryUrl().isBlank()) {
            return evidence.session().repositoryUrl().replace("git@github.com:", "github.com/").replace(".git", "");
        }
        return evidence.session().cwd();
    }

    private String title(WasteCategory category) {
        return switch (category) {
            case WHOLE_REPOSITORY_LOADING -> "Use 190 context before reading broadly";
            case UNRELATED_CONTEXT -> "Add an unrelated-module guardrail";
            case PROMPT_BLOAT, REPEATED_INSTRUCTIONS -> "Reference stable instructions";
            case MISSING_SPEC_REFERENCE -> "Reference the exact requirements path";
            case MISSING_CONTEXT_BOUNDARY, CONTEXT_DRIFT -> "Constrain actual context to the recommended baseline";
            case CACHE_INEFFICIENCY -> "Keep stable prompt and context prefixes";
            case REDUNDANT_FILE_LOADING -> "Avoid repeated file reads";
            case OVERLY_BROAD_TASK -> "Split broad work into smaller slices";
            case OUTPUT_OVEREXPLANATION -> "Request concise output";
            case TOOL_CALL_OVERUSE -> "Start from exact files and acceptance criteria";
        };
    }

    private String description(WasteCategory category) {
        return switch (category) {
            case WHOLE_REPOSITORY_LOADING -> "Begin with the requirements and recommended files, then expand only when evidence requires it.";
            case UNRELATED_CONTEXT -> "State which app layer is in scope and which directories should be avoided.";
            case PROMPT_BLOAT, REPEATED_INSTRUCTIONS -> "Move repeated project rules to stable instruction files and reference them.";
            case MISSING_SPEC_REFERENCE -> "Provide the exact requirements path so the agent does not infer required context.";
            case MISSING_CONTEXT_BOUNDARY, CONTEXT_DRIFT -> "Use the context recommendation baseline as the read list for this task.";
            case CACHE_INEFFICIENCY -> "Keep stable instructions unchanged across runs and avoid varying long prompt prefixes.";
            case REDUNDANT_FILE_LOADING -> "Ask the agent to keep earlier file observations in context and reread only after edits.";
            case OVERLY_BROAD_TASK -> "Reduce the work into one scoped slice with a small validation set.";
            case OUTPUT_OVEREXPLANATION -> "Ask for changed files and test results instead of a detailed walkthrough.";
            case TOOL_CALL_OVERUSE -> "Provide exact files, requirements, and validation commands to reduce discovery calls.";
        };
    }

    private Effort effort(WasteCategory category) {
        return switch (category) {
            case OVERLY_BROAD_TASK, CACHE_INEFFICIENCY -> Effort.MEDIUM;
            default -> Effort.LOW;
        };
    }

    private Risk risk(WasteCategory category) {
        return switch (category) {
            case MISSING_CONTEXT_BOUNDARY, CONTEXT_DRIFT -> Risk.MEDIUM;
            default -> Risk.LOW;
        };
    }

    private String beforeExample(WasteCategory category) {
        return switch (category) {
            case MISSING_SPEC_REFERENCE -> "Implement the token waste advisor.";
            case OUTPUT_OVEREXPLANATION -> "Explain every design decision in detail after the change.";
            default -> "Read the repository and implement the task.";
        };
    }

    private String afterExample(WasteCategory category) {
        return switch (category) {
            case OUTPUT_OVEREXPLANATION -> "Implement the requirement and finish with changed files plus tests run.";
            case UNRELATED_CONTEXT -> "Implement the backend requirement only. Avoid frontend files unless an API contract requires UI changes.";
            default -> "Read AGENTS.md and the exact requirements path. Use recommended files as context and keep changes scoped.";
        };
    }

    private String verification(WasteCategory category) {
        return switch (category) {
            case WHOLE_REPOSITORY_LOADING, CONTEXT_DRIFT, UNRELATED_CONTEXT -> "Compare actual loaded files with 190 recommended files in the next replay.";
            case CACHE_INEFFICIENCY -> "Check cached input token ratio on repeated runs.";
            case REDUNDANT_FILE_LOADING, TOOL_CALL_OVERUSE -> "Replay should show fewer repeated reads and tool events.";
            case OUTPUT_OVEREXPLANATION -> "Output token count should decrease while retaining test evidence.";
            default -> "Re-run the task and compare estimated waste ratio.";
        };
    }
}
