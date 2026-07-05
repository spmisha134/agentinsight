package com.agentinsight.contextrecommendation.scanner;

import com.agentinsight.contextrecommendation.config.ContextRecommendationProfile;
import com.agentinsight.contextrecommendation.config.ContextRecommendationProfileLoader;
import com.agentinsight.contextrecommendation.config.ContextRecommendationProperties;
import com.agentinsight.contextrecommendation.model.ContextItemType;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Component;

@Component
public class RepositoryContextScanner {
    private final ContextRecommendationProperties properties;
    private final ContextRecommendationProfile profile;

    public RepositoryContextScanner(ContextRecommendationProperties properties, ContextRecommendationProfileLoader profileLoader) {
        this.properties = properties;
        this.profile = profileLoader.load(properties.profileNames());
    }

    public RepositoryScanResult scan(Path repositoryRoot) {
        List<String> warnings = new ArrayList<>();
        if (repositoryRoot == null) {
            return new RepositoryScanResult(null, false, List.of(), List.of(), List.of("No repository root is available."));
        }
        Path normalized = repositoryRoot.toAbsolutePath().normalize();
        if (!Files.isDirectory(normalized)) {
            return new RepositoryScanResult(normalized, false, List.of(), List.of(), List.of("Repository path is not readable: " + normalized));
        }

        List<RepositoryFile> files = new ArrayList<>();
        List<RepositoryFile> ignored = new ArrayList<>();
        try (var stream = Files.walk(normalized, properties.maxDepth())) {
            stream
                .filter(path -> !path.equals(normalized))
                .filter(path -> !isIgnored(path, normalized, ignored))
                .filter(Files::isRegularFile)
                .limit(properties.maxFiles())
                .map(path -> toRepositoryFile(normalized, path))
                .forEach(files::add);
        } catch (IOException | SecurityException e) {
            warnings.add("Repository scan completed partially: " + e.getMessage());
        }

        files.sort(Comparator.comparing(RepositoryFile::path));
        ignored.sort(Comparator.comparing(RepositoryFile::path));
        return new RepositoryScanResult(normalized, true, List.copyOf(files), deduplicate(ignored), List.copyOf(warnings));
    }

    private boolean isIgnored(Path path, Path root, List<RepositoryFile> ignored) {
        Path relative = root.relativize(path);
        int index = 0;
        for (Path segment : relative) {
            if (profile.ignoredPathSegments().contains(segment.toString())) {
                if (Files.isDirectory(path)) {
                    Path ignoredRelative = relative.subpath(0, index + 1);
                    ignored.add(new RepositoryFile(ignoredRelative.toString(), classify(ignoredRelative.toString())));
                }
                return true;
            }
            index++;
        }
        return false;
    }

    private RepositoryFile toRepositoryFile(Path root, Path path) {
        String relative = root.relativize(path).toString();
        return new RepositoryFile(relative, classify(relative));
    }

    private ContextItemType classify(String path) {
        String normalized = normalize(path);
        for (ContextRecommendationProfile.ClassificationRule rule : profile.classificationRules()) {
            if (rule.type() != null && rule.patterns().stream().anyMatch(pattern -> matches(normalized, pattern))) {
                return rule.type();
            }
        }
        return ContextItemType.UNKNOWN;
    }

    public boolean matchesArchitectureCandidate(String path) {
        String normalized = normalize(path);
        return profile.architectureCandidatePatterns().stream().anyMatch(pattern -> matches(normalized, pattern));
    }

    private boolean matches(String normalizedPath, String pattern) {
        String normalizedPattern = normalize(pattern);
        if (!normalizedPattern.contains("/") && !normalizedPattern.contains("**")) {
            String fileName = normalizedPath.substring(normalizedPath.lastIndexOf('/') + 1);
            return fileName.matches(globRegex(normalizedPattern, false));
        }
        return normalizedPath.matches(globRegex(normalizedPattern, true));
    }

    private String globRegex(String pattern, boolean fullPath) {
        StringBuilder regex = new StringBuilder("^");
        int index = 0;
        if (fullPath && pattern.startsWith("**/")) {
            regex.append("(?:.*/)?");
            index = 3;
        }
        while (index < pattern.length()) {
            char current = pattern.charAt(index);
            if (current == '*') {
                if (index + 1 < pattern.length() && pattern.charAt(index + 1) == '*') {
                    regex.append(".*");
                    index += 2;
                } else {
                    regex.append("[^/]*");
                    index++;
                }
            } else {
                if ("\\.[]{}()+-^$|".indexOf(current) >= 0) {
                    regex.append('\\');
                }
                regex.append(current);
                index++;
            }
        }
        regex.append("$");
        return regex.toString();
    }

    private String normalize(String value) {
        return value.replace('\\', '/').toLowerCase(Locale.ROOT);
    }

    private List<RepositoryFile> deduplicate(List<RepositoryFile> files) {
        return files.stream().collect(java.util.stream.Collectors.collectingAndThen(
            java.util.stream.Collectors.toMap(RepositoryFile::path, file -> file, (left, right) -> left),
            map -> List.copyOf(map.values())
        ));
    }
}
