package com.agentinsight.promptoptimization.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentinsight.promptoptimization.model.PromptIssueType;
import com.agentinsight.promptoptimization.model.PromptReviewRequest;
import com.agentinsight.promptoptimization.model.TargetAgent;
import org.junit.jupiter.api.Test;

class PromptReviewServiceTest {
    private final PromptReviewService service = new PromptReviewService();

    @Test
    void flagsVaguePromptMissingSpecAndValidation() {
        var response = service.review(new PromptReviewRequest("fix it", TargetAgent.GENERIC, null));

        assertThat(response.issues()).extracting(issue -> issue.type())
            .contains(PromptIssueType.VAGUE_TASK, PromptIssueType.MISSING_SPEC, PromptIssueType.MISSING_VALIDATION);
    }

    @Test
    void flagsExcessiveContext() {
        var response = service.review(new PromptReviewRequest(
            "Read the entire repository and implement docs/prompt-optimization/requirements.md. Keep scoped.",
            TargetAgent.CODEX,
            null
        ));

        assertThat(response.issues()).extracting(issue -> issue.type()).contains(PromptIssueType.EXCESSIVE_CONTEXT);
    }
}
