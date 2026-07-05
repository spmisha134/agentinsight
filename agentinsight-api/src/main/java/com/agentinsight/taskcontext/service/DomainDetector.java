package com.agentinsight.taskcontext.service;

import com.agentinsight.taskcontext.model.DomainCandidate;
import com.agentinsight.taskcontext.model.FileInteraction;
import com.agentinsight.taskcontext.model.SessionContextUsage;
import com.agentinsight.taskcontext.repository.SessionContextUsageRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class DomainDetector {
    private static final Map<String, List<String>> CONFIGURED_HINTS = Map.of(
        "inventory", List.of("expiry", "freezer", "item", "stock", "inventory"),
        "loyalty", List.of("loyalty", "points", "tier", "reward"),
        "stream", List.of("kafka", "topology", "processor", "state", "serde", "stream"),
        "search", List.of("search", "fts", "query", "index"),
        "cost", List.of("cost", "pricing", "token", "cache")
    );

    private final SessionContextUsageRepository usageRepository;
    private final ObjectMapper yamlMapper = new ObjectMapper(new YAMLFactory());

    public DomainDetector(SessionContextUsageRepository usageRepository) {
        this.usageRepository = usageRepository;
    }

    public List<DomainCandidate> detect(String repositoryId, List<String> keywords) {
        if (keywords == null || keywords.isEmpty()) {
            return List.of();
        }
        List<SessionContextUsage> history = repositoryId == null || repositoryId.isBlank()
            ? List.of()
            : usageRepository.findByRepositoryId(repositoryId, 200);
        Map<String, MutableDomain> domains = new LinkedHashMap<>();
        Map<String, List<String>> configuredHints = configuredHints(repositoryId);
        for (String keyword : keywords) {
            for (Map.Entry<String, List<String>> hint : configuredHints.entrySet()) {
                if (hint.getValue().contains(keyword)) {
                    domains.computeIfAbsent(hint.getKey(), MutableDomain::new).matchedKeywords.add(keyword);
                }
            }
        }
        for (SessionContextUsage usage : history) {
            for (FileInteraction interaction : allInteractions(usage)) {
                String path = interaction.path();
                Set<String> segments = pathSegments(path);
                for (String keyword : keywords) {
                    if (segments.contains(keyword) || path.toLowerCase(Locale.ROOT).contains(keyword)) {
                        String domain = domainName(path, keyword);
                        MutableDomain candidate = domains.computeIfAbsent(domain, MutableDomain::new);
                        candidate.matchedKeywords.add(keyword);
                        candidate.matchedPaths.add(path);
                    }
                }
            }
        }
        return domains.values().stream()
            .map(this::toCandidate)
            .sorted(Comparator.comparingDouble(DomainCandidate::confidence).reversed().thenComparing(DomainCandidate::name))
            .limit(5)
            .toList();
    }

    private List<FileInteraction> allInteractions(SessionContextUsage usage) {
        List<FileInteraction> interactions = new ArrayList<>();
        interactions.addAll(usage.filesModified());
        interactions.addAll(usage.filesRead());
        interactions.addAll(usage.filesSearched());
        return interactions;
    }

    private DomainCandidate toCandidate(MutableDomain domain) {
        double confidence = Math.min(0.95, 0.35 + domain.matchedKeywords.size() * 0.18 + Math.min(0.3, domain.matchedPaths.size() * 0.05));
        return new DomainCandidate(
            domain.name,
            Math.round(confidence * 100.0) / 100.0,
            List.copyOf(domain.matchedKeywords),
            List.copyOf(domain.matchedPaths)
        );
    }

    private Set<String> pathSegments(String path) {
        Set<String> segments = new LinkedHashSet<>();
        for (String raw : path.toLowerCase(Locale.ROOT).split("[^a-z0-9]+")) {
            if (raw.length() >= 3) {
                segments.add(raw);
            }
        }
        return segments;
    }

    private String domainName(String path, String keyword) {
        String normalized = path.replace('\\', '/').toLowerCase(Locale.ROOT);
        String[] segments = normalized.split("/");
        for (int index = 0; index < segments.length; index++) {
            if (segments[index].contains(keyword)) {
                if (index > 0 && !genericSegment(segments[index - 1])) {
                    return segments[index - 1];
                }
                return keyword;
            }
        }
        return keyword;
    }

    private boolean genericSegment(String segment) {
        return Set.of("src", "main", "test", "java", "kotlin", "resources", "docs", "specs").contains(segment);
    }

    private Map<String, List<String>> configuredHints(String repositoryId) {
        Map<String, List<String>> hints = new LinkedHashMap<>(CONFIGURED_HINTS);
        if (repositoryId == null || repositoryId.isBlank()) {
            return hints;
        }
        try {
            Path rulesPath = Path.of(repositoryId).resolve(".agentinsight/context-rules.yml").normalize();
            if (!Files.isRegularFile(rulesPath) || !Files.isReadable(rulesPath)) {
                return hints;
            }
            JsonNode domainHints = yamlMapper.readTree(Files.readString(rulesPath)).path("domainHints");
            if (!domainHints.isObject()) {
                return hints;
            }
            domainHints.properties().forEach(entry -> {
                JsonNode keywords = entry.getValue().path("keywords");
                if (keywords.isArray()) {
                    List<String> values = new ArrayList<>();
                    keywords.forEach(keyword -> {
                        if (keyword.isTextual() && !keyword.asText().isBlank()) {
                            values.add(keyword.asText().toLowerCase(Locale.ROOT));
                        }
                    });
                    if (!values.isEmpty()) {
                        hints.put(entry.getKey(), List.copyOf(values));
                    }
                }
            });
        } catch (Exception ignored) {
            return hints;
        }
        return hints;
    }

    private static class MutableDomain {
        private final String name;
        private final LinkedHashSet<String> matchedKeywords = new LinkedHashSet<>();
        private final LinkedHashSet<String> matchedPaths = new LinkedHashSet<>();

        private MutableDomain(String name) {
            this.name = name;
        }
    }
}
