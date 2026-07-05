package com.agentinsight.contextrecommendation.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentinsight.contextrecommendation.model.ContextItemType;
import java.util.List;
import org.junit.jupiter.api.Test;

class ContextRecommendationProfileLoaderTest {
    @Test
    void loadsAndMergesApplicationTypeProfilesFromResourceFiles() {
        ContextRecommendationProfile profile = new ContextRecommendationProfileLoader()
            .load(List.of("common", "java", "kotlin", "spring", "node"));

        assertThat(profile.ignoredPathSegments()).contains(".git", "node_modules", "target");
        assertThat(profile.classificationRules())
            .anySatisfy(rule -> {
                assertThat(rule.type()).isEqualTo(ContextItemType.BACKEND_SOURCE);
                assertThat(rule.patterns()).contains("**/src/main/java/**");
            })
            .anySatisfy(rule -> {
                assertThat(rule.type()).isEqualTo(ContextItemType.BACKEND_SOURCE);
                assertThat(rule.patterns()).contains("**/src/main/kotlin/**");
            })
            .anySatisfy(rule -> {
                assertThat(rule.type()).isEqualTo(ContextItemType.FRONTEND_SOURCE);
                assertThat(rule.patterns()).contains("**/src/components/**");
            });
        assertThat(profile.architectureCandidatePatterns()).contains("application.yml", "package.json", "**/service/**");
    }
}
