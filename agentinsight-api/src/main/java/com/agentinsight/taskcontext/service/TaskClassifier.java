package com.agentinsight.taskcontext.service;

import com.agentinsight.taskcontext.model.TaskType;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class TaskClassifier {
    private static final Map<TaskType, List<String>> RULES = new EnumMap<>(TaskType.class);

    static {
        RULES.put(TaskType.FEATURE, List.of("add", "implement", "create", "support", "introduce", "enable", "build"));
        RULES.put(TaskType.BUG_FIX, List.of("fix", "bug", "broken", "error", "failing", "failure", "regression", "crash"));
        RULES.put(TaskType.REFACTOR, List.of("refactor", "restructure", "simplify", "rename", "extract", "clean up"));
        RULES.put(TaskType.TEST_GENERATION, List.of("test", "tests", "coverage", "integration test", "unit test", "e2e"));
        RULES.put(TaskType.DOCUMENTATION, List.of("doc", "docs", "documentation", "readme", "runbook", "guide"));
        RULES.put(TaskType.ARCHITECTURE, List.of("architecture", "design", "proposal", "adr", "approach"));
        RULES.put(TaskType.DEPENDENCY_CONFIGURATION, List.of("dependency", "dependencies", "configuration", "config", "gradle", "maven", "npm", "vite"));
        RULES.put(TaskType.MIGRATION, List.of("migrate", "migration", "upgrade", "move from", "move to", "port"));
        RULES.put(TaskType.PERFORMANCE_OPTIMIZATION, List.of("optimize", "performance", "slow", "latency", "throughput", "speed"));
        RULES.put(TaskType.CLEANUP, List.of("cleanup", "clean up", "remove unused", "dead code", "tidy"));
    }

    public TaskTypeClassification classify(String task) {
        if (task == null || task.isBlank()) {
            return new TaskTypeClassification(TaskType.UNKNOWN, 0.0);
        }
        String normalized = task.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", " ").trim();
        TaskType bestType = TaskType.UNKNOWN;
        int bestScore = 0;
        int secondScore = 0;
        for (Map.Entry<TaskType, List<String>> entry : RULES.entrySet()) {
            int score = score(normalized, entry.getValue());
            if (score > bestScore) {
                secondScore = bestScore;
                bestScore = score;
                bestType = entry.getKey();
            } else if (score > secondScore) {
                secondScore = score;
            }
        }
        if (bestScore == 0) {
            return new TaskTypeClassification(TaskType.UNKNOWN, 0.25);
        }
        double confidence = Math.min(0.95, 0.55 + (bestScore * 0.15) - (secondScore * 0.05));
        return new TaskTypeClassification(bestType, round(confidence));
    }

    private int score(String normalized, List<String> phrases) {
        int score = 0;
        for (String phrase : phrases) {
            String normalizedPhrase = phrase.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", " ").trim();
            if (normalized.contains(normalizedPhrase)) {
                score += normalizedPhrase.contains(" ") ? 2 : 1;
            }
        }
        return score;
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    public record TaskTypeClassification(TaskType taskType, double confidence) {}
}
