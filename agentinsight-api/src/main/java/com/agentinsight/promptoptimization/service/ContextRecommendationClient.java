package com.agentinsight.promptoptimization.service;

import com.agentinsight.contextrecommendation.model.ContextRecommendationResponse;
import com.agentinsight.promptoptimization.model.PromptOptimizationRequest;
import java.util.Optional;

public interface ContextRecommendationClient {
    Optional<ContextRecommendationResponse> recommendations(PromptOptimizationRequest request);
}

