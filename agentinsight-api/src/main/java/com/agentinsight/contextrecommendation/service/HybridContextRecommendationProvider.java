package com.agentinsight.contextrecommendation.service;

import com.agentinsight.contextrecommendation.model.ContextRecommendationResponse;
import com.agentinsight.contextrecommendation.model.RecommendationMode;
import java.nio.file.Path;
import org.springframework.stereotype.Component;

@Component
public class HybridContextRecommendationProvider {
    private final StaticContextRecommendationProvider staticProvider;

    public HybridContextRecommendationProvider(StaticContextRecommendationProvider staticProvider) {
        this.staticProvider = staticProvider;
    }

    public ContextRecommendationResponse recommend(Path repositoryRoot, ContextRecommendationRequest request) {
        return staticProvider.recommend(repositoryRoot, request, RecommendationMode.HYBRID);
    }
}

