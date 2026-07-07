package com.agentinsight.promptoptimization.service;

import com.agentinsight.promptoptimization.model.PromptIssue;
import com.agentinsight.promptoptimization.model.PromptIssueType;
import com.agentinsight.promptoptimization.model.PromptReviewRequest;
import com.agentinsight.promptoptimization.model.PromptReviewResponse;
import com.agentinsight.promptoptimization.model.PromptWasteLevel;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;

@Service
public class PromptReviewService {
    public PromptReviewResponse review(PromptReviewRequest request) {
        String prompt = request.prompt() == null ? "" : request.prompt();
        String normalized = prompt.toLowerCase(Locale.ROOT);
        List<PromptIssue> issues = new ArrayList<>();
        if (prompt.strip().split("\\s+").length < 6 || normalized.matches(".*\\b(fix|implement|update|improve)\\b\\.?")) {
            issues.add(issue(PromptIssueType.VAGUE_TASK, "Task definition is too broad.", "Name the exact requirement, endpoint, UI, or behavior to change."));
        }
        if (!normalized.contains("spec") && !normalized.contains("requirements")) {
            issues.add(issue(PromptIssueType.MISSING_SPEC, "No clear requirements reference found.", "Reference the relevant requirements file or issue."));
        }
        if (normalized.contains("whole repo") || normalized.contains("entire repository") || normalized.contains("read everything")) {
            issues.add(issue(PromptIssueType.EXCESSIVE_CONTEXT, "Prompt asks for excessive repository context.", "List only relevant files or use context recommendations."));
        }
        if (count(normalized, "senior engineer") > 0 || count(normalized, "think step by step") > 0) {
            issues.add(issue(PromptIssueType.REPEATED_INSTRUCTIONS, "Prompt contains generic agent instructions that add token waste.", "Rely on repository instruction files instead."));
        }
        if (!normalized.contains("guardrail") && !normalized.contains("scoped") && !normalized.contains("unrelated")) {
            issues.add(issue(PromptIssueType.MISSING_GUARDRAILS, "Prompt does not constrain implementation scope.", "Add no-unrelated-changes and no-refactor guardrails."));
        }
        if (!normalized.contains("test") && !normalized.contains("build") && !normalized.contains("validation")) {
            issues.add(issue(PromptIssueType.MISSING_VALIDATION, "Prompt does not mention validation.", "Tell the agent which tests or builds to run."));
        }
        int score = Math.max(0, 100 - issues.size() * 15 - Math.max(0, prompt.length() - 2500) / 100);
        PromptWasteLevel waste = score >= 80 ? PromptWasteLevel.LOW : score >= 55 ? PromptWasteLevel.MEDIUM : PromptWasteLevel.HIGH;
        return new PromptReviewResponse(score, waste, List.copyOf(issues), suggestedPrompt(request, issues));
    }

    private PromptIssue issue(PromptIssueType type, String message, String recommendation) {
        return new PromptIssue(type, message, recommendation);
    }

    private int count(String value, String token) {
        return value.split(java.util.regex.Pattern.quote(token), -1).length - 1;
    }

    private String suggestedPrompt(PromptReviewRequest request, List<PromptIssue> issues) {
        if (issues.isEmpty()) {
            return request.prompt();
        }
        return """
            Task:
            <state the concrete task>

            Requirements:
            <requirements path or issue>

            Read only relevant context.
            Keep changes scoped. Do not refactor unrelated code.
            Run relevant tests/build and summarize validation.""";
    }
}
