package com.agentinsight.promptoptimization.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentinsight.promptoptimization.model.PromptComparisonRequest;
import com.agentinsight.promptoptimization.model.TargetAgent;
import org.junit.jupiter.api.Test;

class PromptComparisonServiceTest {
    @Test
    void prefersFocusedPromptWithRequirementGuardrailsAndValidation() {
        PromptComparisonService service = new PromptComparisonService(new PromptReviewService());

        var response = service.compare(new PromptComparisonRequest(
            "Read the whole repo and improve it",
            "Implement docs/prompt-optimization/requirements.md. Keep changes scoped. Run tests and build.",
            TargetAgent.CODEX,
            null
        ));

        assertThat(response.winner()).isEqualTo("B");
        assertThat(response.promptBScore()).isGreaterThan(response.promptAScore());
        assertThat(response.reasons()).isNotEmpty();
    }
}
