package com.agentinsight.contextrecommendation.service;

import com.agentinsight.contextrecommendation.model.ContextItemType;
import com.agentinsight.contextrecommendation.model.ContextRecommendationItem;
import com.agentinsight.contextrecommendation.model.ContextRecommendationResponse;
import com.agentinsight.contextrecommendation.model.RecommendationMode;
import com.agentinsight.contextrecommendation.model.RecommendationSource;
import com.agentinsight.contextrecommendation.scanner.RepositoryContextScanner;
import com.agentinsight.contextrecommendation.scanner.RepositoryFile;
import com.agentinsight.contextrecommendation.scanner.RepositoryScanResult;
import com.agentinsight.contextrecommendation.scanner.SpecificationContextScanner;
import com.agentinsight.contextrecommendation.scanner.SpecificationScanResult;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class StaticContextRecommendationProvider {
    private final RepositoryContextScanner repositoryScanner;
    private final SpecificationContextScanner specificationScanner;
    private final ContextReductionEstimator reductionEstimator;

    public StaticContextRecommendationProvider(
        RepositoryContextScanner repositoryScanner,
        SpecificationContextScanner specificationScanner,
        ContextReductionEstimator reductionEstimator
    ) {
        this.repositoryScanner = repositoryScanner;
        this.specificationScanner = specificationScanner;
        this.reductionEstimator = reductionEstimator;
    }

    public ContextRecommendationResponse recommend(Path repositoryRoot, ContextRecommendationRequest request, RecommendationMode mode) {
        RepositoryScanResult repositoryScan = repositoryScanner.scan(repositoryRoot);
        SpecificationScanResult specScan = specificationScanner.scan(repositoryScan.repositoryRoot(), request.specPath());
        List<String> warnings = new ArrayList<>();
        warnings.addAll(repositoryScan.warnings());
        warnings.addAll(specScan.warnings());

        if (!repositoryScan.available()) {
            return new ContextRecommendationResponse(
                RecommendationMode.UNAVAILABLE,
                0.0,
                0,
                List.of(),
                List.of(),
                warnings.isEmpty() ? List.of("No repository context or historical data is available.") : List.copyOf(warnings)
            );
        }

        Set<String> keywords = new LinkedHashSet<>(specScan.keywords());
        keywords.addAll(keywords(request.task()));
        List<ContextRecommendationItem> recommended = new ArrayList<>();
        specScan.files().forEach(file -> recommended.add(item(
            file,
            RecommendationSource.SPECIFICATION,
            0.96,
            "Specification path matches the requested task."
        )));

        repositoryScan.files().stream()
            .filter(file -> isArchitectureCandidate(file) || matchesKeywords(file.path(), keywords))
            .map(file -> item(file, sourceFor(file), confidence(file, keywords), reason(file, keywords)))
            .sorted(Comparator.comparingDouble(ContextRecommendationItem::confidence).reversed().thenComparing(ContextRecommendationItem::path))
            .forEach(recommended::add);

        List<ContextRecommendationItem> dedupedRecommended = deduplicate(recommended).stream()
            .limit(request.limit())
            .toList();
        List<ContextRecommendationItem> ignored = ignoredItems(repositoryScan, keywords).stream()
            .limit(Math.max(8, request.limit() / 2))
            .toList();
        int reduction = reductionEstimator.estimate(repositoryScan.files().size() + repositoryScan.ignoredCandidates().size(), dedupedRecommended.size(), ignored.size());
        double confidence = dedupedRecommended.isEmpty() ? 0.0 : dedupedRecommended.stream().mapToDouble(ContextRecommendationItem::confidence).average().orElse(0.0);
        return new ContextRecommendationResponse(mode, round(confidence), reduction, dedupedRecommended, ignored, List.copyOf(warnings));
    }

    public RepositoryScanResult scan(Path repositoryRoot) {
        return repositoryScanner.scan(repositoryRoot);
    }

    private ContextRecommendationItem item(RepositoryFile file, RecommendationSource source, double confidence, String reason) {
        return new ContextRecommendationItem(file.path(), file.type(), source, round(confidence), reason);
    }

    private RecommendationSource sourceFor(RepositoryFile file) {
        if (file.type() == ContextItemType.BACKEND_SOURCE || file.type() == ContextItemType.FRONTEND_SOURCE || file.type() == ContextItemType.TEST) {
            return RecommendationSource.ARCHITECTURE_CONVENTION;
        }
        return RecommendationSource.REPOSITORY;
    }

    private boolean isArchitectureCandidate(RepositoryFile file) {
        return repositoryScanner.matchesArchitectureCandidate(file.path());
    }

    private boolean matchesKeywords(String path, Set<String> keywords) {
        String normalized = path.toLowerCase(Locale.ROOT);
        return keywords.stream().anyMatch(normalized::contains);
    }

    private double confidence(RepositoryFile file, Set<String> keywords) {
        double score = switch (file.type()) {
            case SPEC -> 0.90;
            case TEST -> 0.78;
            case BACKEND_SOURCE, FRONTEND_SOURCE -> 0.74;
            case CONFIG -> 0.66;
            case DOC -> 0.62;
            case UNKNOWN -> 0.45;
        };
        if (matchesKeywords(file.path(), keywords)) {
            score += 0.14;
        }
        return Math.min(0.94, score);
    }

    private String reason(RepositoryFile file, Set<String> keywords) {
        if (matchesKeywords(file.path(), keywords)) {
            return "Path matches task or specification keywords.";
        }
        return switch (file.type()) {
            case BACKEND_SOURCE -> "Backend source follows the service/controller architecture used by this task.";
            case FRONTEND_SOURCE -> "Frontend source follows the feature UI structure used by this task.";
            case TEST -> "Tests are likely needed to validate this feature.";
            case CONFIG -> "Configuration may affect local API, build, or database behavior.";
            case DOC -> "Documentation helps validate the implementation contract.";
            case SPEC -> "Specification context defines the feature contract.";
            case UNKNOWN -> "Repository structure suggests this file may be related.";
        };
    }

    private List<ContextRecommendationItem> ignoredItems(RepositoryScanResult scan, Set<String> keywords) {
        List<ContextRecommendationItem> ignored = new ArrayList<>();
        scan.ignoredCandidates().forEach(file -> ignored.add(item(
            file,
            RecommendationSource.REPOSITORY,
            0.70,
            "Generated or dependency directory is unlikely to be useful task context."
        )));
        scan.files().stream()
            .filter(file -> file.type() == ContextItemType.UNKNOWN || file.type() == ContextItemType.CONFIG)
            .filter(file -> !matchesKeywords(file.path(), keywords))
            .filter(file -> !isArchitectureCandidate(file))
            .limit(30)
            .forEach(file -> ignored.add(item(
                file,
                RecommendationSource.REPOSITORY,
                0.58,
                "File does not match task keywords or known feature architecture paths."
            )));
        return deduplicate(ignored);
    }

    private List<ContextRecommendationItem> deduplicate(List<ContextRecommendationItem> items) {
        LinkedHashMap<String, ContextRecommendationItem> byPath = new LinkedHashMap<>();
        for (ContextRecommendationItem item : items) {
            byPath.merge(item.path(), item, (existing, next) -> existing.confidence() >= next.confidence() ? existing : next);
        }
        return List.copyOf(byPath.values());
    }

    private Set<String> keywords(String value) {
        if (value == null || value.isBlank()) {
            return Set.of();
        }
        Set<String> terms = new LinkedHashSet<>();
        for (String token : value.toLowerCase(Locale.ROOT).split("[^a-z0-9]+")) {
            if (token.length() >= 3 && !List.of("the", "and", "for", "with", "add", "fix").contains(token)) {
                terms.add(token);
            }
        }
        return terms;
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
