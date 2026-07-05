package com.agentinsight.contextrecommendation.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentinsight.contextrecommendation.ContextRecommendationTestFixtures;
import com.agentinsight.contextrecommendation.model.ContextItemType;
import com.agentinsight.contextrecommendation.model.RecommendationMode;
import com.agentinsight.contextrecommendation.scanner.RepositoryContextScanner;
import com.agentinsight.contextrecommendation.scanner.SpecificationContextScanner;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class StaticContextRecommendationProviderTest {
    @TempDir
    Path tempDir;

    @Test
    void generatesStaticRecommendationsFromFixtureRepositoryAndSpecPath() throws Exception {
        Path repo = tempDir.resolve("fixture-repo");
        Files.createDirectories(repo.resolve("specs/190-context-recommendation-engine"));
        Files.createDirectories(repo.resolve("agentinsight-api/src/main/java/com/agentinsight/contextrecommendation/service"));
        Files.createDirectories(repo.resolve("agentinsight-api/src/test/java/com/agentinsight/contextrecommendation/service"));
        Files.createDirectories(repo.resolve("agentinsight-ui/src/features/context-recommendations/components"));
        Files.createDirectories(repo.resolve("node_modules/library"));
        Files.writeString(repo.resolve("specs/190-context-recommendation-engine/requirements.md"), "# Requirements");
        Files.writeString(repo.resolve("agentinsight-api/src/main/java/com/agentinsight/contextrecommendation/service/ContextRecommendationService.java"), "class ContextRecommendationService {}");
        Files.writeString(repo.resolve("agentinsight-api/src/test/java/com/agentinsight/contextrecommendation/service/ContextRecommendationServiceTest.java"), "class ContextRecommendationServiceTest {}");
        Files.writeString(repo.resolve("agentinsight-ui/src/features/context-recommendations/components/context-recommendation-screen.tsx"), "export function Screen() { return null; }");

        StaticContextRecommendationProvider provider = new StaticContextRecommendationProvider(
            new RepositoryContextScanner(ContextRecommendationTestFixtures.scannerProperties(), ContextRecommendationTestFixtures.profileLoader()),
            new SpecificationContextScanner(),
            new ContextReductionEstimator()
        );

        var response = provider.recommend(
            repo,
            new ContextRecommendationRequest(null, "Implement context recommendation engine", "specs/190-context-recommendation-engine", 20),
            RecommendationMode.STATIC
        );

        assertThat(response.mode()).isEqualTo(RecommendationMode.STATIC);
        assertThat(response.recommendedItems()).isNotEmpty();
        assertThat(response.recommendedItems())
            .anySatisfy(item -> {
                assertThat(item.path()).endsWith("requirements.md");
                assertThat(item.type()).isEqualTo(ContextItemType.SPEC);
            })
            .anySatisfy(item -> assertThat(item.type()).isEqualTo(ContextItemType.BACKEND_SOURCE))
            .anySatisfy(item -> assertThat(item.type()).isEqualTo(ContextItemType.TEST));
        assertThat(response.ignoredItems()).isNotEmpty();
        assertThat(response.estimatedTokenReduction()).isBetween(0, 95);
        assertThat(response.warnings()).isEmpty();
    }

    @Test
    void missingSpecPathReturnsWarningWithoutFailingStaticRecommendations() throws Exception {
        Path repo = tempDir.resolve("fixture-repo");
        Files.createDirectories(repo.resolve("agentinsight-api/src/main/java/com/agentinsight/contextrecommendation/service"));
        Files.writeString(repo.resolve("agentinsight-api/src/main/java/com/agentinsight/contextrecommendation/service/ContextRecommendationService.java"), "class ContextRecommendationService {}");

        StaticContextRecommendationProvider provider = new StaticContextRecommendationProvider(
            new RepositoryContextScanner(ContextRecommendationTestFixtures.scannerProperties(), ContextRecommendationTestFixtures.profileLoader()),
            new SpecificationContextScanner(),
            new ContextReductionEstimator()
        );

        var response = provider.recommend(
            repo,
            new ContextRecommendationRequest(null, "context recommendation", "specs/missing", 20),
            RecommendationMode.STATIC
        );

        assertThat(response.mode()).isEqualTo(RecommendationMode.STATIC);
        assertThat(response.recommendedItems()).isNotEmpty();
        assertThat(response.warnings()).anyMatch(warning -> warning.contains("Spec path was not found"));
    }
}
