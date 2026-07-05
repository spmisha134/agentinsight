package com.agentinsight.promptoptimization.service;

import com.agentinsight.contextrecommendation.model.ContextRecommendationResponse;
import com.agentinsight.contextrecommendation.service.ContextRecommendationRequest;
import com.agentinsight.contextrecommendation.service.ContextRecommendationService;
import com.agentinsight.promptoptimization.model.PromptOptimizationRequest;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class InternalContextRecommendationClient implements ContextRecommendationClient {
    private final ContextRecommendationService service;

    public InternalContextRecommendationClient(ContextRecommendationService service) {
        this.service = service;
    }

    @Override
    public Optional<ContextRecommendationResponse> recommendations(PromptOptimizationRequest request) {
        try {
            ContextRecommendationResponse response = service.recommendations(
                new ContextRecommendationRequest(request.repositoryId(), request.task(), request.specPath(), limit(request))
            );
            return response.recommendedItems().isEmpty() && response.ignoredItems().isEmpty()
                ? Optional.empty()
                : Optional.of(response);
        } catch (Exception ignored) {
            return Optional.empty();
        }
    }

    private int limit(PromptOptimizationRequest request) {
        return switch (request.sizeMode()) {
            case MINIMAL -> 5;
            case BALANCED -> 12;
            case DETAILED -> 25;
        };
    }
}

