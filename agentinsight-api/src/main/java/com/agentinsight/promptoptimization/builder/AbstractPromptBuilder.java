package com.agentinsight.promptoptimization.builder;

import com.agentinsight.promptoptimization.model.PromptOptimizationRequest;
import com.agentinsight.promptoptimization.model.PromptSizeMode;
import java.util.List;
import java.util.StringJoiner;

abstract class AbstractPromptBuilder implements PromptBuilder {
    protected String balanced(PromptBuildContext context, String opening, String sourceLabel) {
        PromptOptimizationRequest request = context.request();
        StringJoiner prompt = new StringJoiner("\n\n");
        prompt.add(opening);
        addSection(prompt, "Task:", request.task());
        addSection(prompt, sourceLabel + ":", request.specPath());
        addList(prompt, "Relevant context to read:", context.contextToRead());
        addList(prompt, "Likely unrelated context to avoid:", context.contextToAvoid());
        prompt.add("""
            Requirements:
            - Implement according to the documented requirements.
            - Keep changes scoped to this feature.
            - Reuse existing AgentInsight architecture and conventions.
            - Do not refactor unrelated modules.
            - Do not rename existing APIs, packages, tables, or UI routes unless required by the spec.
            - Add or update tests required by the spec.
            - Update documentation where required.""");
        prompt.add("""
            Validation:
            - Run relevant backend tests.
            - Run relevant frontend build or tests.
            - Verify acceptance criteria.""");
        prompt.add("""
            Final response:
            - Summary of changes
            - Tests added or updated
            - Remaining gaps or assumptions""");
        return prompt.toString();
    }

    protected String minimal(PromptBuildContext context, String opening) {
        PromptOptimizationRequest request = context.request();
        StringJoiner prompt = new StringJoiner("\n\n");
        prompt.add(opening);
        addSection(prompt, "Implement:", request.specPath() == null || request.specPath().isBlank() ? request.task() : request.specPath());
        addList(prompt, "Use only relevant context:", context.contextToRead());
        prompt.add("Keep changes scoped. Do not modify unrelated modules. Run tests and summarize changes.");
        return prompt.toString();
    }

    protected String detailed(PromptBuildContext context, String opening, String sourceLabel) {
        return balanced(context, opening, sourceLabel) + "\n\nAcceptance:\n- Validate every applicable acceptance criterion.\n- Preserve existing behavior outside this feature.";
    }

    protected String bySize(PromptBuildContext context, String minimalOpening, String balancedOpening, String sourceLabel) {
        PromptSizeMode mode = context.request().sizeMode();
        if (mode == PromptSizeMode.MINIMAL) {
            return minimal(context, minimalOpening);
        }
        if (mode == PromptSizeMode.DETAILED) {
            return detailed(context, balancedOpening, sourceLabel);
        }
        return balanced(context, balancedOpening, sourceLabel);
    }

    private void addSection(StringJoiner prompt, String label, String value) {
        if (value != null && !value.isBlank()) {
            prompt.add(label + "\n" + value.strip());
        }
    }

    private void addList(StringJoiner prompt, String label, List<String> values) {
        if (values == null || values.isEmpty()) {
            return;
        }
        prompt.add(label + "\n" + values.stream().map(value -> "- " + value).reduce((a, b) -> a + "\n" + b).orElse(""));
    }
}
