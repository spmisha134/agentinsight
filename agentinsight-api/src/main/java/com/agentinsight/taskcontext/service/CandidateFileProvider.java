package com.agentinsight.taskcontext.service;

import com.agentinsight.taskcontext.model.FileInteraction;
import com.agentinsight.taskcontext.model.FileRole;
import com.agentinsight.taskcontext.model.SessionContextUsage;
import com.agentinsight.taskcontext.repository.SessionContextUsageRepository;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class CandidateFileProvider {
    private static final int MAX_REPOSITORY_FILES = 10_000;
    private static final int MAX_DEPTH = 20;

    private final SessionContextUsageRepository usageRepository;

    public CandidateFileProvider(SessionContextUsageRepository usageRepository) {
        this.usageRepository = usageRepository;
    }

    public List<CandidateFile> candidates(String repositoryId, List<String> keywords) {
        Map<String, MutableCandidate> candidates = new LinkedHashMap<>();
        if (repositoryId != null && !repositoryId.isBlank()) {
            addRepositoryFiles(repositoryId, candidates);
            for (SessionContextUsage usage : usageRepository.findByRepositoryId(repositoryId, 500)) {
                for (FileInteraction interaction : allInteractions(usage)) {
                    MutableCandidate candidate = candidates.computeIfAbsent(interaction.path(), path -> new MutableCandidate(path, role(path), estimateTokens(path)));
                    candidate.historicalSupportCount += Math.max(1, interaction.count());
                    candidate.lastSeenAtMs = Math.max(candidate.lastSeenAtMs, interaction.lastSeenAt() == null ? usage.sourceUpdatedAtMs() : interaction.lastSeenAt());
                }
            }
        }
        if (candidates.isEmpty()) {
            addColdStartCandidates(keywords, candidates);
        }
        return candidates.values().stream()
            .map(candidate -> new CandidateFile(candidate.path, candidate.role, candidate.estimatedTokens, candidate.historicalSupportCount, candidate.lastSeenAtMs))
            .toList();
    }

    private void addRepositoryFiles(String repositoryId, Map<String, MutableCandidate> candidates) {
        Path root;
        try {
            root = Path.of(repositoryId).toAbsolutePath().normalize();
        } catch (Exception e) {
            return;
        }
        if (!Files.isDirectory(root)) {
            return;
        }
        try (var stream = Files.walk(root, MAX_DEPTH)) {
            stream
                .filter(path -> !path.equals(root))
                .filter(path -> !ignored(root, path))
                .filter(Files::isRegularFile)
                .limit(MAX_REPOSITORY_FILES)
                .forEach(path -> {
                    String relative = root.relativize(path).toString().replace('\\', '/');
                    candidates.putIfAbsent(relative, new MutableCandidate(relative, role(relative), estimateTokens(path)));
                });
        } catch (IOException | SecurityException ignored) {
            // Repository scans are best effort. Historical candidates remain available.
        }
    }

    private void addColdStartCandidates(List<String> keywords, Map<String, MutableCandidate> candidates) {
        candidates.put("AGENTS.md", new MutableCandidate("AGENTS.md", FileRole.INSTRUCTION, 400));
        candidates.put("README.md", new MutableCandidate("README.md", FileRole.DOCUMENTATION, 800));
        for (String keyword : keywords) {
            candidates.put("docs/" + keyword + ".md", new MutableCandidate("docs/" + keyword + ".md", FileRole.DOCUMENTATION, 600));
            candidates.put("src/main/**/" + keyword + "/**", new MutableCandidate("src/main/**/" + keyword + "/**", FileRole.SOURCE, 1000));
            candidates.put("src/test/**/" + keyword + "/**", new MutableCandidate("src/test/**/" + keyword + "/**", FileRole.TEST, 900));
        }
    }

    private List<FileInteraction> allInteractions(SessionContextUsage usage) {
        java.util.ArrayList<FileInteraction> interactions = new java.util.ArrayList<>();
        interactions.addAll(usage.filesRead());
        interactions.addAll(usage.filesModified());
        interactions.addAll(usage.filesSearched());
        return interactions;
    }

    boolean ignored(Path root, Path path) {
        Path relative = root.relativize(path);
        for (Path segment : relative) {
            String value = segment.toString();
            if (value.equals(".git") || value.equals("node_modules") || value.equals("target") || value.equals("build") || value.equals("dist")) {
                return true;
            }
        }
        return false;
    }

    private FileRole role(String path) {
        String normalized = path.toLowerCase(Locale.ROOT);
        if (normalized.endsWith("agents.md") || normalized.endsWith("claude.md") || normalized.endsWith("gemini.md")) return FileRole.INSTRUCTION;
        if (normalized.endsWith("readme.md") || normalized.startsWith("docs/") || normalized.contains("/docs/") || normalized.startsWith("specs/")) return FileRole.DOCUMENTATION;
        if (normalized.contains("/test/") || normalized.startsWith("src/test") || normalized.contains("test.")) return FileRole.TEST;
        if (normalized.contains("migration") || normalized.endsWith(".sql")) return FileRole.MIGRATION;
        if (normalized.endsWith("build.gradle") || normalized.endsWith("build.gradle.kts") || normalized.endsWith("pom.xml") || normalized.endsWith("package.json")) return FileRole.BUILD;
        if (normalized.endsWith(".yml") || normalized.endsWith(".yaml") || normalized.endsWith(".properties") || normalized.endsWith(".json")) return FileRole.CONFIGURATION;
        if (normalized.contains("/generated/") || normalized.contains("/build/")) return FileRole.GENERATED;
        if (normalized.matches(".*\\.(java|kt|ts|tsx|js|jsx|py)$")) return FileRole.SOURCE;
        return FileRole.UNKNOWN;
    }

    private int estimateTokens(Path path) {
        try {
            long bytes = Files.size(path);
            return (int) Math.max(50, Math.min(20_000, bytes / 4));
        } catch (Exception e) {
            return estimateTokens(path.toString());
        }
    }

    private int estimateTokens(String path) {
        return switch (role(path)) {
            case INSTRUCTION -> 500;
            case DOCUMENTATION -> 800;
            case TEST -> 900;
            case SOURCE -> 1_000;
            case CONFIGURATION, BUILD, MIGRATION -> 400;
            case GENERATED -> 4_000;
            case UNKNOWN -> 600;
        };
    }

    private static class MutableCandidate {
        private final String path;
        private final FileRole role;
        private final int estimatedTokens;
        private int historicalSupportCount;
        private long lastSeenAtMs;

        private MutableCandidate(String path, FileRole role, int estimatedTokens) {
            this.path = path;
            this.role = role;
            this.estimatedTokens = estimatedTokens;
        }
    }
}
