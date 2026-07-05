package com.agentinsight.tokenwaste.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentinsight.contextrecommendation.model.ContextItemType;
import com.agentinsight.contextrecommendation.model.ContextRecommendationItem;
import com.agentinsight.contextrecommendation.model.ContextRecommendationResponse;
import com.agentinsight.contextrecommendation.model.RecommendationMode;
import com.agentinsight.contextrecommendation.model.RecommendationSource;
import com.agentinsight.cost.model.CostBreakdown;
import com.agentinsight.session.model.SessionSummary;
import com.agentinsight.tokenwaste.model.WasteCategory;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class WasteCategoryEngineTest {
    private final WasteCategoryEngine engine = new WasteCategoryEngine(new ImpactEstimator());

    @Test
    void comparesLoadedFilesWithContextRecommendationBaseline() {
        List<String> loaded = java.util.stream.IntStream.range(0, 40)
            .mapToObj(index -> "agentinsight-api/src/main/java/File" + index + ".java")
            .toList();
        var evidence = evidence(loaded, recommendation(List.of("agentinsight-api/src/main/java/File1.java", "agentinsight-api/src/main/java/File2.java")));

        var causes = engine.classify(evidence);

        assertThat(causes).extracting(cause -> cause.type())
            .contains(WasteCategory.WHOLE_REPOSITORY_LOADING, WasteCategory.CONTEXT_DRIFT);
        assertThat(causes).allSatisfy(cause -> assertThat(cause.evidenceItems()).isNotEmpty());
    }

    @Test
    void flagsFrontendFilesForBackendTask() {
        var evidence = evidence(
            List.of("agentinsight-ui/src/features/dashboard/components/overview-screen.tsx"),
            recommendation(List.of("agentinsight-api/src/main/java/com/agentinsight/service/Foo.java"))
        );

        var causes = engine.classify(evidence);

        assertThat(causes).extracting(cause -> cause.type()).contains(WasteCategory.UNRELATED_CONTEXT);
    }

    private TokenWasteEvidence evidence(List<String> loadedPaths, ContextRecommendationResponse recommendation) {
        return new TokenWasteEvidence(
            new SessionSummary("session-1", "backend service task", "/tmp/agentinsight", null, "main", "gpt-5", 1, 2, 60_000, new CostBreakdown(BigDecimal.ONE, BigDecimal.ZERO, BigDecimal.ONE, BigDecimal.TEN, BigDecimal.ZERO)),
            Optional.empty(),
            Optional.of(recommendation),
            "Implement backend service and controller only",
            loadedPaths,
            List.of(),
            40_000,
            5_000,
            1_000,
            List.of()
        );
    }

    private ContextRecommendationResponse recommendation(List<String> paths) {
        return new ContextRecommendationResponse(
            RecommendationMode.STATIC,
            0.8,
            20,
            paths.stream()
                .map(path -> new ContextRecommendationItem(path, ContextItemType.BACKEND_SOURCE, RecommendationSource.REPOSITORY, 0.8, "test"))
                .toList(),
            List.of(),
            List.of()
        );
    }
}
