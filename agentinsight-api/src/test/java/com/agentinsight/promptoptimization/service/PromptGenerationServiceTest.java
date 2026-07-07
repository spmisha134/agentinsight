package com.agentinsight.promptoptimization.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentinsight.contextrecommendation.model.ContextItemType;
import com.agentinsight.contextrecommendation.model.ContextRecommendationItem;
import com.agentinsight.contextrecommendation.model.ContextRecommendationResponse;
import com.agentinsight.contextrecommendation.model.RecommendationMode;
import com.agentinsight.contextrecommendation.model.RecommendationSource;
import com.agentinsight.promptoptimization.builder.CodexPromptBuilder;
import com.agentinsight.promptoptimization.builder.GeminiPromptBuilder;
import com.agentinsight.promptoptimization.builder.GenericPromptBuilder;
import com.agentinsight.promptoptimization.model.PromptOptimizationRequest;
import com.agentinsight.promptoptimization.model.PromptSizeMode;
import com.agentinsight.promptoptimization.model.TargetAgent;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class PromptGenerationServiceTest {
    @Test
    void generatesGeminiPromptWithContextRecommendations() {
        PromptGenerationService service = service(Optional.of(new ContextRecommendationResponse(
            RecommendationMode.STATIC,
            0.8,
            68,
            List.of(new ContextRecommendationItem("docs/prompt-optimization/requirements.md", ContextItemType.SPEC, RecommendationSource.SPECIFICATION, 0.9, "Requirements")),
            List.of(new ContextRecommendationItem("node_modules", ContextItemType.UNKNOWN, RecommendationSource.REPOSITORY, 0.7, "Dependency")),
            List.of()
        )));

        var response = service.generate(new PromptOptimizationRequest(
            "Implement prompt optimization assistant",
            "docs/prompt-optimization/requirements.md",
            "agentinsight",
            TargetAgent.GEMINI,
            PromptSizeMode.BALANCED
        ));

        assertThat(response.usedContextRecommendations()).isTrue();
        assertThat(response.contextRecommendationMode()).isEqualTo(RecommendationMode.STATIC);
        assertThat(response.prompt()).contains("Read and follow GEMINI.md");
        assertThat(response.prompt()).doesNotContain("AGENTS.md");
        assertThat(response.prompt()).contains("Validation:");
        assertThat(response.contextToRead()).contains("docs/prompt-optimization/requirements.md");
        assertThat(response.contextToAvoid()).contains("node_modules");
    }

    @Test
    void generatesFallbackPromptWhenContextRecommendationsAreUnavailable() {
        PromptGenerationService service = service(Optional.empty());

        var response = service.generate(new PromptOptimizationRequest(
            "Implement prompt optimization assistant",
            "docs/prompt-optimization/requirements.md",
            null,
            TargetAgent.CODEX,
            PromptSizeMode.MINIMAL
        ));

        assertThat(response.usedContextRecommendations()).isFalse();
        assertThat(response.warnings()).anyMatch(warning -> warning.contains("Context recommendations are unavailable"));
        assertThat(response.prompt()).contains(".agents guidance");
        assertThat(response.contextToRead()).contains("AGENTS.md", ".agents/skills", "docs/prompt-optimization/requirements.md");
    }

    private PromptGenerationService service(Optional<ContextRecommendationResponse> contextResponse) {
        return new PromptGenerationService(
            request -> contextResponse,
            List.of(new GeminiPromptBuilder(), new CodexPromptBuilder(), new GenericPromptBuilder()),
            new PromptSavingsEstimator(),
            new NoopHistoryService()
        );
    }

    private static class NoopHistoryService extends PromptHistoryService {
        NoopHistoryService() {
            super(null);
        }

        @Override
        public void save(PromptOptimizationRequest request, com.agentinsight.promptoptimization.model.PromptOptimizationResponse response) {
        }
    }
}
