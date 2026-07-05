package com.agentinsight.promptoptimization.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentinsight.contextrecommendation.model.RecommendationMode;
import com.agentinsight.promptoptimization.model.PromptComparisonRequest;
import com.agentinsight.promptoptimization.model.PromptComparisonResponse;
import com.agentinsight.promptoptimization.model.PromptOptimizationRequest;
import com.agentinsight.promptoptimization.model.PromptOptimizationResponse;
import com.agentinsight.promptoptimization.model.PromptReviewRequest;
import com.agentinsight.promptoptimization.model.PromptReviewResponse;
import com.agentinsight.promptoptimization.model.PromptSizeMode;
import com.agentinsight.promptoptimization.model.PromptWasteLevel;
import com.agentinsight.promptoptimization.model.TargetAgent;
import com.agentinsight.promptoptimization.service.PromptOptimizationService;
import java.util.List;
import org.junit.jupiter.api.Test;

class PromptOptimizationControllerTest {
    @Test
    void exposesGenerateReviewCompareAndHistoryEndpoints() {
        PromptOptimizationController controller = new PromptOptimizationController(new FakeService());

        assertThat(controller.generate(new PromptOptimizationRequest("task", "spec", null, TargetAgent.GEMINI, PromptSizeMode.BALANCED)).prompt()).contains("prompt");
        assertThat(controller.review(new PromptReviewRequest("fix it", TargetAgent.GENERIC, null)).estimatedWasteLevel()).isEqualTo(PromptWasteLevel.LOW);
        assertThat(controller.compare(new PromptComparisonRequest("a", "b", TargetAgent.GENERIC, null)).winner()).isEqualTo("A");
        assertThat(controller.history()).isEmpty();
    }

    private static class FakeService extends PromptOptimizationService {
        FakeService() {
            super(null, null, null, null);
        }

        @Override
        public PromptOptimizationResponse generate(PromptOptimizationRequest request) {
            return new PromptOptimizationResponse(TargetAgent.GEMINI, PromptSizeMode.BALANCED, true, RecommendationMode.STATIC, 50, "prompt", List.of(), List.of(), List.of());
        }

        @Override
        public PromptReviewResponse review(PromptReviewRequest request) {
            return new PromptReviewResponse(100, PromptWasteLevel.LOW, List.of(), request.prompt());
        }

        @Override
        public PromptComparisonResponse compare(PromptComparisonRequest request) {
            return new PromptComparisonResponse("A", 90, 70, List.of("A is better"));
        }

        @Override
        public java.util.List<com.agentinsight.promptoptimization.model.PromptHistoryItem> history() {
            return List.of();
        }
    }
}
