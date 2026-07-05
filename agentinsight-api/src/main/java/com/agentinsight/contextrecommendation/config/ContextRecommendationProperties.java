package com.agentinsight.contextrecommendation.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "agentinsight.context-recommendations")
public record ContextRecommendationProperties(
    int maxDepth,
    int maxFiles,
    List<String> profileNames
) {
    public ContextRecommendationProperties {
        if (maxDepth <= 0) {
            maxDepth = 14;
        }
        if (maxFiles <= 0) {
            maxFiles = 10_000;
        }
        profileNames = profileNames == null || profileNames.isEmpty()
            ? List.of("common", "java", "kotlin", "spring", "node")
            : List.copyOf(profileNames);
    }
}
