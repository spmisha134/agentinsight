package com.agentinsight.taskcontext.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentinsight.config.AgentInsightProperties;
import com.agentinsight.cost.model.Pricing;
import com.agentinsight.cost.service.CostCalculator;
import com.agentinsight.cost.service.PricingProperties;
import com.agentinsight.cost.service.PricingService;
import com.agentinsight.taskcontext.model.FeedbackType;
import com.agentinsight.taskcontext.model.FileInteraction;
import com.agentinsight.taskcontext.model.FileInteractionAction;
import com.agentinsight.taskcontext.model.RecommendationFeedback;
import com.agentinsight.taskcontext.model.SessionContextUsage;
import com.agentinsight.taskcontext.repository.ContextRecommendationRepository;
import com.agentinsight.taskcontext.repository.RecommendationFeedbackRepository;
import com.agentinsight.taskcontext.repository.SessionContextUsageRepository;
import com.agentinsight.taskcontext.repository.TaskClassificationRepository;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ContextRecommendationEngineTest {
    @TempDir
    Path tempDir;

    @Test
    void ranksKeywordAndHistoricalMatchesAndPersistsRecommendation() throws Exception {
        Path db = tempDir.resolve("agentinsight.sqlite");
        createSchema(db);
        Path repo = createRepository();
        AgentInsightProperties properties = properties(db);
        SessionContextUsageRepository usageRepository = new SessionContextUsageRepository(properties);
        usageRepository.save(usage("session-1", repo.toString(), "src/main/java/inventory/FreezerItemService.java"));
        ContextRecommendationEngine engine = engine(properties);

        var recommendation = engine.analyze(repo.toString(), "Add expiry tracking to freezer item", new AnalyzeOptions(5, 10_000, true, true, true));

        assertThat(recommendation.id()).startsWith("rec_");
        assertThat(recommendation.recommendedFiles()).extracting("path").contains("src/main/java/inventory/FreezerItemService.java");
        assertThat(recommendation.recommendedFiles().getFirst().reason()).isNotBlank();
        assertThat(recommendation.avoidedPaths()).isNotEmpty();
        assertThat(recommendation.optimizedPrompt().body()).contains("Task:", "Read first:", "Validation:");
        assertThat(engine.getRecommendation(recommendation.id()).task()).contains("expiry");
    }

    @Test
    void feedbackAdjustsFutureRankingWithinRepositoryScope() throws Exception {
        Path db = tempDir.resolve("agentinsight.sqlite");
        createSchema(db);
        Path repo = createRepository();
        AgentInsightProperties properties = properties(db);
        RecommendationFeedbackRepository feedbackRepository = new RecommendationFeedbackRepository(properties);
        feedbackRepository.save(new RecommendationFeedback("fb-1", "rec-old", repo.toString(), "src/main/java/inventory/FreezerItemRepository.java", FeedbackType.USEFUL, null, 1));
        feedbackRepository.save(new RecommendationFeedback("fb-2", "rec-old", repo.toString(), "src/main/java/inventory/FreezerItemService.java", FeedbackType.INCORRECT_FILE, null, 2));
        ContextRecommendationEngine engine = engine(properties);

        var recommendation = engine.analyze(repo.toString(), "Add expiry tracking to freezer item", new AnalyzeOptions(3, 10_000, true, true, true));

        assertThat(recommendation.recommendedFiles().getFirst().path()).isEqualTo("src/main/java/inventory/FreezerItemRepository.java");
    }

    @Test
    void enforcesTokenBudgetAndRejectsPathTraversal() throws Exception {
        Path db = tempDir.resolve("agentinsight.sqlite");
        createSchema(db);
        Path repo = createRepository();
        ContextRecommendationEngine engine = engine(properties(db));

        var recommendation = engine.analyze(repo.toString(), "Add expiry tracking to freezer item", new AnalyzeOptions(1, 700, true, true, true));

        assertThat(recommendation.recommendedFiles()).hasSize(1);
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> engine.analyze("../secret", "task", AnalyzeOptions.defaults()))
            .hasMessageContaining("invalid");
    }

    @Test
    void handlesSyntheticLargeRepositoryQuicklyAndIgnoresGeneratedDirectories() throws Exception {
        Path db = tempDir.resolve("agentinsight.sqlite");
        createSchema(db);
        Path repo = tempDir.resolve("large-repo");
        Files.createDirectories(repo.resolve("src/main/java/domain"));
        Files.createDirectories(repo.resolve("node_modules/pkg"));
        for (int index = 0; index < 10_000; index++) {
            Files.writeString(repo.resolve("src/main/java/domain/File" + index + ".java"), "class File" + index + " {}\n");
        }
        Files.writeString(repo.resolve("node_modules/pkg/ignored.js"), "ignored");
        ContextRecommendationEngine engine = engine(properties(db));

        long started = System.nanoTime();
        var recommendation = engine.analyze(repo.toString(), "Add domain File9999 support", new AnalyzeOptions(10, 20_000, true, true, true));
        long elapsedMs = java.util.concurrent.TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started);

        assertThat(elapsedMs).isLessThan(2_000);
        assertThat(recommendation.recommendedFiles()).noneMatch(file -> file.path().contains("node_modules"));
    }

    private ContextRecommendationEngine engine(AgentInsightProperties properties) {
        SessionContextUsageRepository usageRepository = new SessionContextUsageRepository(properties);
        TaskClassificationRepository classificationRepository = new TaskClassificationRepository(properties);
        RecommendationFeedbackRepository feedbackRepository = new RecommendationFeedbackRepository(properties);
        return new ContextRecommendationEngine(
            new TaskClassificationService(new KeywordExtractor(), new TaskClassifier(), new DomainDetector(usageRepository), classificationRepository),
            classificationRepository,
            new CandidateFileProvider(usageRepository),
            new FileScoringService(),
            new TokenBudgetAllocator(),
            new AvoidedPathRecommender(),
            new OptimizedPromptGenerator(),
            new ContextRecommendationRepository(properties),
            feedbackRepository,
            usageRepository,
            new CostCalculator(),
            new PricingService(new PricingProperties(Map.of("default", new Pricing(BigDecimal.ONE, BigDecimal.ZERO, BigDecimal.TEN))))
        );
    }

    private Path createRepository() throws Exception {
        Path repo = tempDir.resolve("repo");
        Files.createDirectories(repo.resolve("src/main/java/inventory"));
        Files.createDirectories(repo.resolve("src/test/java/inventory"));
        Files.createDirectories(repo.resolve("src/main/java/ocr"));
        Files.writeString(repo.resolve("AGENTS.md"), "Follow tests.");
        Files.writeString(repo.resolve("README.md"), "Inventory app.");
        Files.writeString(repo.resolve("src/main/java/inventory/FreezerItemService.java"), "class FreezerItemService {}\n");
        Files.writeString(repo.resolve("src/main/java/inventory/FreezerItemRepository.java"), "class FreezerItemRepository {}\n");
        Files.writeString(repo.resolve("src/test/java/inventory/FreezerItemIntegrationTest.java"), "class FreezerItemIntegrationTest {}\n");
        Files.writeString(repo.resolve("src/main/java/ocr/OcrService.java"), "class OcrService {}\n");
        return repo;
    }

    private SessionContextUsage usage(String sessionId, String repositoryId, String path) {
        return new SessionContextUsage(
            sessionId,
            sessionId,
            repositoryId,
            "CODEX",
            "gpt-5",
            "feature",
            "Add expiry tracking",
            List.of("expiry", "tracking"),
            List.of(new FileInteraction(path, FileInteractionAction.READ, 1, 1L, 2L, null)),
            List.of(new FileInteraction(path, FileInteractionAction.MODIFY, 2, 2L, 3L, null)),
            List.of(),
            List.of(),
            20_000,
            1_000,
            0,
            null,
            "unknown",
            1,
            2,
            3,
            4
        );
    }

    private void createSchema(Path db) throws Exception {
        Files.createFile(db);
        try (var connection = DriverManager.getConnection("jdbc:sqlite:" + db);
             var statement = connection.createStatement()) {
            for (String migration : List.of("V3__task_context_usage.sql", "V4__task_classifications.sql", "V5__task_context_recommendations_feedback.sql")) {
                for (String sql : Files.readString(Path.of("src/main/resources/db/migration/" + migration)).split(";")) {
                    if (!sql.isBlank()) {
                        statement.execute(sql);
                    }
                }
            }
        }
    }

    private AgentInsightProperties properties(Path db) {
        return new AgentInsightProperties(tempDir.resolve("codex"), tempDir.resolve("data"), db);
    }
}
