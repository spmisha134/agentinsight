package com.agentinsight.contextrecommendation;

import com.agentinsight.contextrecommendation.config.ContextRecommendationProfileLoader;
import com.agentinsight.contextrecommendation.config.ContextRecommendationProperties;
import java.util.List;

public final class ContextRecommendationTestFixtures {
    private ContextRecommendationTestFixtures() {}

    public static ContextRecommendationProperties scannerProperties() {
        return new ContextRecommendationProperties(
            14,
            10_000,
            List.of("common", "java", "kotlin", "spring", "node")
        );
    }

    public static ContextRecommendationProfileLoader profileLoader() {
        return new ContextRecommendationProfileLoader();
    }
}
