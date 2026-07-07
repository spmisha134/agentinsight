package com.agentinsight.tokenwaste.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentinsight.promptoptimization.model.PromptOptimizationRequest;
import com.agentinsight.promptoptimization.model.PromptOptimizationResponse;
import com.agentinsight.promptoptimization.service.PromptOptimizationService;
import com.agentinsight.tokenwaste.model.InstructionAnalysisRequest;
import com.agentinsight.tokenwaste.model.WasteCategory;
import java.util.List;
import org.junit.jupiter.api.Test;

class InstructionWasteAnalyzerTest {
    private final InstructionWasteAnalyzer analyzer = new InstructionWasteAnalyzer(new FakePromptOptimizationService());

    @Test
    void flagsWholeRepositoryLoadingAndMissingSpec() {
        var response = analyzer.analyze(new InstructionAnalysisRequest(
            "Read the entire repo and implement token waste advisor",
            "",
            "CODEX"
        ));

        assertThat(response.evidenceQuality().name()).isEqualTo("LOW");
        assertThat(response.issues()).extracting(issue -> issue.type())
            .contains(WasteCategory.WHOLE_REPOSITORY_LOADING, WasteCategory.MISSING_SPEC_REFERENCE);
        assertThat(response.recommendations())
            .allSatisfy(action -> assertThat(action.evidenceItems()).isNotEmpty());
    }

    @Test
    void flagsRepeatedInstructionsAndPromptBloat() {
        String prompt = ("Requirement-driven development. Never modify unrelated files. Acceptance criteria. Definition of done. ").repeat(80);

        var response = analyzer.analyze(new InstructionAnalysisRequest(prompt, "docs/token-waste-advisor/requirements.md", "CODEX"));

        assertThat(response.issues()).extracting(issue -> issue.type())
            .contains(WasteCategory.REPEATED_INSTRUCTIONS, WasteCategory.PROMPT_BLOAT);
    }

    private static class FakePromptOptimizationService extends PromptOptimizationService {
        FakePromptOptimizationService() {
            super(null, null, null, null);
        }

        @Override
        public PromptOptimizationResponse generate(PromptOptimizationRequest request) {
            return new PromptOptimizationResponse(
                request.targetAgent(),
                request.sizeMode(),
                false,
                null,
                20,
                "Read AGENTS.md and " + request.specPath() + ". Implement only these requirements and run focused tests.",
                List.of(),
                List.of(),
                List.of()
            );
        }
    }
}
