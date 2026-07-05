package com.agentinsight.taskcontext.service;

import com.agentinsight.taskcontext.model.AvoidedPath;
import com.agentinsight.taskcontext.model.RecommendedFile;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class AvoidedPathRecommender {
    public List<AvoidedPath> recommend(List<CandidateFile> candidates, List<RecommendedFile> selected, List<String> keywords) {
        Map<String, AvoidedPath> avoided = new LinkedHashMap<>();
        for (CandidateFile candidate : candidates) {
            if (matches(candidate.path(), keywords)) {
                continue;
            }
            String directory = topDirectory(candidate.path());
            if (!directory.isBlank() && !directory.equals("src") && !directory.equals("docs")) {
                avoided.putIfAbsent(directory + "/**", new AvoidedPath(directory + "/**", "No task keyword or historical signal matched this area.", 0.65));
            }
            if (avoided.size() >= 5) {
                break;
            }
        }
        return List.copyOf(avoided.values());
    }

    private boolean matches(String path, List<String> keywords) {
        String normalized = path.toLowerCase(Locale.ROOT);
        return keywords.stream().anyMatch(normalized::contains);
    }

    private String topDirectory(String path) {
        String normalized = path.replace('\\', '/');
        int slash = normalized.indexOf('/');
        if (slash <= 0) {
            return "";
        }
        if (normalized.startsWith("src/main/") || normalized.startsWith("src/test/")) {
            String[] parts = normalized.split("/");
            return parts.length > 3 ? String.join("/", java.util.Arrays.copyOfRange(parts, 0, 4)) : "src";
        }
        return normalized.substring(0, slash);
    }
}
