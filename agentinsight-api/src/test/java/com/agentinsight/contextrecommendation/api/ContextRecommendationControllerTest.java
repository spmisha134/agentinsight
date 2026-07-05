package com.agentinsight.contextrecommendation.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentinsight.contextrecommendation.model.ContextRecommendationOverview;
import com.agentinsight.contextrecommendation.model.ContextRecommendationResponse;
import com.agentinsight.contextrecommendation.model.DependencyInsightsResponse;
import com.agentinsight.contextrecommendation.model.RecommendationMode;
import com.agentinsight.contextrecommendation.model.SimilarTaskResponse;
import com.agentinsight.contextrecommendation.service.ContextRecommendationRequest;
import com.agentinsight.contextrecommendation.service.ContextRecommendationService;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class ContextRecommendationControllerTest {
    @Test
    void delegatesApiContractEndpointsToService() {
        FakeService service = new FakeService();
        ContextRecommendationController controller = new ContextRecommendationController(service);

        assertThat(controller.overview(null, "task", "specs/190").mode()).isEqualTo(RecommendationMode.STATIC);
        assertThat(controller.recommendations(null, "task", "specs/190", 10).mode()).isEqualTo(RecommendationMode.STATIC);
        assertThat(controller.similarTasks(null, "task", "specs/190").similarTasks()).isEmpty();
        assertThat(controller.dependencies(null, "task", "specs/190").nodes()).isEmpty();
        assertThat(service.lastRequest.task()).isEqualTo("task");
        assertThat(service.lastRequest.specPath()).isEqualTo("specs/190");
    }

    private static class FakeService extends ContextRecommendationService {
        private ContextRecommendationRequest lastRequest;

        FakeService() {
            super(null, null, null, null, null, null);
        }

        @Override
        public ContextRecommendationOverview overview(ContextRecommendationRequest request) {
            lastRequest = request;
            return new ContextRecommendationOverview(RecommendationMode.STATIC, true, false, true, 1, 0, 50, Instant.EPOCH, List.of());
        }

        @Override
        public ContextRecommendationResponse recommendations(ContextRecommendationRequest request) {
            lastRequest = request;
            return new ContextRecommendationResponse(RecommendationMode.STATIC, 0.8, 50, List.of(), List.of(), List.of());
        }

        @Override
        public SimilarTaskResponse similarTasks(ContextRecommendationRequest request) {
            lastRequest = request;
            return new SimilarTaskResponse(RecommendationMode.STATIC, false, List.of(), "No historical task data available. Static repository recommendations are being used.");
        }

        @Override
        public DependencyInsightsResponse dependencies(ContextRecommendationRequest request) {
            lastRequest = request;
            return new DependencyInsightsResponse(RecommendationMode.STATIC, List.of(), List.of(), List.of());
        }

        @Override
        public java.util.List<com.agentinsight.contextrecommendation.model.SpecPathOption> specPaths(String repositoryId) {
            return List.of(new com.agentinsight.contextrecommendation.model.SpecPathOption("specs/190-context-recommendation-engine-spec", "190-context-recommendation-engine-spec"));
        }
    }
}
