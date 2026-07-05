package com.agentinsight.contextrecommendation.config;

import com.agentinsight.contextrecommendation.model.ContextItemType;
import java.util.List;

public record ContextRecommendationProfile(
    List<String> ignoredPathSegments,
    List<ClassificationRule> classificationRules,
    List<String> architectureCandidatePatterns
) {
    public ContextRecommendationProfile {
        ignoredPathSegments = ignoredPathSegments == null ? List.of() : List.copyOf(ignoredPathSegments);
        classificationRules = classificationRules == null ? List.of() : List.copyOf(classificationRules);
        architectureCandidatePatterns = architectureCandidatePatterns == null ? List.of() : List.copyOf(architectureCandidatePatterns);
    }

    public static ContextRecommendationProfile empty() {
        return new ContextRecommendationProfile(List.of(), List.of(), List.of());
    }

    public record ClassificationRule(
        ContextItemType type,
        List<String> patterns
    ) {
        public ClassificationRule {
            patterns = patterns == null ? List.of() : List.copyOf(patterns);
        }
    }
}
