package com.agentinsight.contextrecommendation.scanner;

import com.agentinsight.contextrecommendation.model.ContextItemType;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class SpecificationContextScanner {
    public SpecificationScanResult scan(Path repositoryRoot, String specPath) {
        if (specPath == null || specPath.isBlank()) {
            return new SpecificationScanResult(false, false, List.of(), Set.of(), List.of());
        }

        Path resolved = resolveSpecPath(repositoryRoot, specPath.strip());
        if (resolved == null || !Files.exists(resolved)) {
            return new SpecificationScanResult(true, false, List.of(), keywords(specPath), List.of("Spec path was not found: " + specPath));
        }

        List<RepositoryFile> files;
        try (var stream = Files.walk(resolved, 2)) {
            files = stream
                .filter(Files::isRegularFile)
                .map(path -> new RepositoryFile(displayPath(repositoryRoot, path), ContextItemType.SPEC))
                .sorted(java.util.Comparator.comparing(RepositoryFile::path))
                .toList();
        } catch (IOException | SecurityException e) {
            return new SpecificationScanResult(true, true, List.of(), keywords(specPath), List.of("Spec scan completed partially: " + e.getMessage()));
        }
        Set<String> terms = new LinkedHashSet<>(keywords(specPath));
        files.forEach(file -> terms.addAll(keywords(file.path())));
        return new SpecificationScanResult(true, true, files, Set.copyOf(terms), List.of());
    }

    private Path resolveSpecPath(Path repositoryRoot, String specPath) {
        Path candidate = Path.of(specPath);
        if (candidate.isAbsolute()) {
            return candidate.normalize();
        }
        if (repositoryRoot != null) {
            Path fromRoot = repositoryRoot.resolve(specPath).normalize();
            if (Files.exists(fromRoot)) {
                return fromRoot;
            }
            Path resourceRoot = repositoryRoot.getParent() == null
                ? null
                : repositoryRoot.getParent().resolve("application-build-resources/AgentInsight").normalize();
            if (resourceRoot != null) {
                Path fromResources = resourceRoot.resolve(specPath).normalize();
                if (Files.exists(fromResources)) {
                    return fromResources;
                }
            }
        }
        return candidate.normalize();
    }

    private String displayPath(Path repositoryRoot, Path path) {
        Path normalized = path.toAbsolutePath().normalize();
        if (repositoryRoot != null) {
            Path root = repositoryRoot.toAbsolutePath().normalize();
            if (normalized.startsWith(root)) {
                return root.relativize(normalized).toString();
            }
            if (root.getParent() != null && normalized.startsWith(root.getParent())) {
                return root.getParent().relativize(normalized).toString();
            }
        }
        return normalized.toString();
    }

    private Set<String> keywords(String value) {
        Set<String> terms = new LinkedHashSet<>();
        Arrays.stream(value.toLowerCase(Locale.ROOT).split("[^a-z0-9]+"))
            .filter(term -> term.length() >= 3)
            .filter(term -> !List.of("src", "main", "java", "test", "spec", "specs").contains(term))
            .forEach(terms::add);
        return terms;
    }
}

