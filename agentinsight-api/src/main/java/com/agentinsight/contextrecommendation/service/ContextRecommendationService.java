package com.agentinsight.contextrecommendation.service;

import com.agentinsight.contextrecommendation.model.ContextRecommendationItem;
import com.agentinsight.contextrecommendation.model.ContextRecommendationOverview;
import com.agentinsight.contextrecommendation.model.ContextRecommendationResponse;
import com.agentinsight.contextrecommendation.model.ContextItemType;
import com.agentinsight.contextrecommendation.model.DependencyEdge;
import com.agentinsight.contextrecommendation.model.DependencyInsightsResponse;
import com.agentinsight.contextrecommendation.model.DependencyNode;
import com.agentinsight.contextrecommendation.model.RecommendationMode;
import com.agentinsight.contextrecommendation.model.RecommendationSource;
import com.agentinsight.contextrecommendation.model.SimilarTaskResponse;
import com.agentinsight.contextrecommendation.model.SpecPathOption;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class ContextRecommendationService {
    private final RepositoryRootResolver rootResolver;
    private final StaticContextRecommendationProvider staticProvider;
    private final HistoricalContextRecommendationProvider historicalProvider;
    private final HybridContextRecommendationProvider hybridProvider;
    private final RecommendationModeSelector modeSelector;
    private final SpecPathDiscoveryService specPathDiscoveryService;
    private final Clock clock;

    @Autowired
    public ContextRecommendationService(
        RepositoryRootResolver rootResolver,
        StaticContextRecommendationProvider staticProvider,
        HistoricalContextRecommendationProvider historicalProvider,
        HybridContextRecommendationProvider hybridProvider,
        RecommendationModeSelector modeSelector,
        SpecPathDiscoveryService specPathDiscoveryService
    ) {
        this(rootResolver, staticProvider, historicalProvider, hybridProvider, modeSelector, specPathDiscoveryService, Clock.systemUTC());
    }

    ContextRecommendationService(
        RepositoryRootResolver rootResolver,
        StaticContextRecommendationProvider staticProvider,
        HistoricalContextRecommendationProvider historicalProvider,
        HybridContextRecommendationProvider hybridProvider,
        RecommendationModeSelector modeSelector,
        SpecPathDiscoveryService specPathDiscoveryService,
        Clock clock
    ) {
        this.rootResolver = rootResolver;
        this.staticProvider = staticProvider;
        this.historicalProvider = historicalProvider;
        this.hybridProvider = hybridProvider;
        this.modeSelector = modeSelector;
        this.specPathDiscoveryService = specPathDiscoveryService;
        this.clock = clock;
    }

    public ContextRecommendationOverview overview(ContextRecommendationRequest request) {
        Path root = rootResolver.resolve(request.repositoryId()).orElse(null);
        boolean repositoryAvailable = root != null && staticProvider.scan(root).available();
        boolean historicalAvailable = historicalProvider.hasHistoricalData();
        RecommendationMode mode = modeSelector.select(repositoryAvailable, historicalAvailable);
        var recommendations = recommendations(request);
        return new ContextRecommendationOverview(
            recommendations.mode(),
            repositoryAvailable,
            historicalAvailable,
            !recommendations.recommendedItems().isEmpty(),
            recommendations.recommendedItems().size(),
            recommendations.ignoredItems().size(),
            recommendations.estimatedTokenReduction(),
            Instant.now(clock),
            recommendations.warnings()
        );
    }

    public com.agentinsight.contextrecommendation.model.ContextRecommendationResponse recommendations(ContextRecommendationRequest request) {
        Path root = rootResolver.resolve(request.repositoryId()).orElse(null);
        boolean repositoryAvailable = root != null && staticProvider.scan(root).available();
        boolean historicalAvailable = historicalProvider.hasHistoricalData();
        RecommendationMode mode = modeSelector.select(repositoryAvailable, historicalAvailable);
        if (mode == RecommendationMode.HYBRID) {
            return hybridProvider.recommend(root, request);
        }
        if (mode == RecommendationMode.STATIC) {
            return staticProvider.recommend(root, request, RecommendationMode.STATIC);
        }
        if (mode == RecommendationMode.HISTORICAL) {
            return new com.agentinsight.contextrecommendation.model.ContextRecommendationResponse(
                RecommendationMode.HISTORICAL,
                0.0,
                0,
                List.of(),
                List.of(),
                List.of("Repository unavailable. Historical recommendation details are reserved for a future implementation.")
            );
        }
        return new com.agentinsight.contextrecommendation.model.ContextRecommendationResponse(
            RecommendationMode.UNAVAILABLE,
            0.0,
            0,
            List.of(),
            List.of(),
            List.of("No repository context or historical data is available.")
        );
    }

    public SimilarTaskResponse similarTasks(ContextRecommendationRequest request) {
        Path root = rootResolver.resolve(request.repositoryId()).orElse(null);
        boolean repositoryAvailable = root != null && staticProvider.scan(root).available();
        RecommendationMode mode = modeSelector.select(repositoryAvailable, historicalProvider.hasHistoricalData());
        return historicalProvider.similarTasks(mode, request.task());
    }

    public DependencyInsightsResponse dependencies(ContextRecommendationRequest request) {
        var response = recommendations(request);
        List<DependencyNode> nodes = response.recommendedItems().stream()
            .limit(12)
            .map(item -> new DependencyNode(item.path(), item.type()))
            .toList();
        List<DependencyEdge> edges = new ArrayList<>();
        for (int index = 1; index < nodes.size(); index++) {
            edges.add(new DependencyEdge(nodes.get(0).path(), nodes.get(index).path(), relationship(response.recommendedItems().get(index))));
        }
        return new DependencyInsightsResponse(response.mode(), nodes, edges, response.warnings());
    }

    public List<SpecPathOption> specPaths(String repositoryId) {
        return specPathDiscoveryService.discover(repositoryId);
    }

    public ContextRecommendationResponse recommendationsFromSpecFile(String task, String fileName, String content, int limit) {
        String enrichedTask = String.join(" ", List.of(
            task == null ? "" : task,
            fileName == null ? "" : fileName,
            content == null ? "" : content.substring(0, Math.min(content.length(), 4_000))
        ));
        ContextRecommendationResponse response = recommendations(new ContextRecommendationRequest(null, enrichedTask, null, limit));
        ContextRecommendationItem selectedSpec = new ContextRecommendationItem(
            fileName == null || fileName.isBlank() ? "selected-spec-file" : fileName,
            ContextItemType.SPEC,
            RecommendationSource.SPECIFICATION,
            0.96,
            "Selected local spec file was used as task context."
        );
        List<ContextRecommendationItem> recommendedItems = new ArrayList<>();
        recommendedItems.add(selectedSpec);
        recommendedItems.addAll(response.recommendedItems());
        return new ContextRecommendationResponse(
            response.mode(),
            response.confidence(),
            response.estimatedTokenReduction(),
            recommendedItems.stream()
                .collect(java.util.stream.Collectors.toMap(ContextRecommendationItem::path, item -> item, (left, right) -> left, java.util.LinkedHashMap::new))
                .values()
                .stream()
                .limit(limit <= 0 ? 25 : limit)
                .toList(),
            response.ignoredItems(),
            response.warnings()
        );
    }

    private String relationship(ContextRecommendationItem item) {
        return switch (item.type()) {
            case SPEC -> "SPECIFIES";
            case TEST -> "VALIDATED_BY";
            case BACKEND_SOURCE, FRONTEND_SOURCE -> "RELATED_FEATURE_SOURCE";
            default -> "RELATED_CONTEXT";
        };
    }
}
