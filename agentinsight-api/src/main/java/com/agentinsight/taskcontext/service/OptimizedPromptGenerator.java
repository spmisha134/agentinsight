package com.agentinsight.taskcontext.service;

import com.agentinsight.taskcontext.model.AvoidedPath;
import com.agentinsight.taskcontext.model.FileRole;
import com.agentinsight.taskcontext.model.OptimizedPrompt;
import com.agentinsight.taskcontext.model.RecommendedFile;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class OptimizedPromptGenerator {
    public OptimizedPrompt generate(String task, List<RecommendedFile> recommendedFiles, List<AvoidedPath> avoidedPaths) {
        List<String> readFirst = recommendedFiles.stream()
            .filter(file -> file.confidence() >= 0.25)
            .map(RecommendedFile::path)
            .toList();
        List<String> avoid = avoidedPaths.stream().map(AvoidedPath::path).toList();
        List<String> requirements = List.of("Follow the repository specification and existing project rules.", "Keep changes scoped to the requested task.");
        List<String> constraints = List.of("Do not read or modify unrelated provider source files.", "Do not ignore tests, security checks, or project rules.");
        List<String> deliverables = List.of("Implementation changes", "Focused tests", "Validation summary");
        List<String> validation = validationCommands(recommendedFiles);
        OptimizedPrompt.Sections sections = new OptimizedPrompt.Sections(task, readFirst, avoid, requirements, constraints, deliverables, validation);
        return new OptimizedPrompt(title(task), body(sections), sections);
    }

    private List<String> validationCommands(List<RecommendedFile> recommendedFiles) {
        List<String> commands = new ArrayList<>();
        boolean java = recommendedFiles.stream().anyMatch(file -> file.path().endsWith(".java") || file.path().contains("build.gradle"));
        boolean frontend = recommendedFiles.stream().anyMatch(file -> file.path().endsWith(".ts") || file.path().endsWith(".tsx") || file.path().contains("package.json"));
        if (java) {
            commands.add("./gradlew test");
        }
        if (frontend) {
            commands.add("npm run build");
        }
        if (commands.isEmpty() || recommendedFiles.stream().anyMatch(file -> file.role() == FileRole.TEST)) {
            commands.add("Run the relevant test suite for the changed area.");
        }
        return commands.stream().distinct().toList();
    }

    private String body(OptimizedPrompt.Sections sections) {
        return """
            Task:
            %s

            Read first:
            %s

            Do not inspect unless required:
            %s

            Requirements:
            %s

            Project constraints:
            %s

            Deliverables:
            %s

            Validation:
            %s
            """.formatted(
            sections.task(),
            bullets(sections.contextToRead()),
            bullets(sections.contextToAvoid()),
            bullets(sections.requirements()),
            bullets(sections.constraints()),
            bullets(sections.deliverables()),
            bullets(sections.validation())
        ).trim();
    }

    private String bullets(List<String> values) {
        if (values.isEmpty()) {
            return "- None identified";
        }
        return values.stream().map(value -> "- " + value).collect(java.util.stream.Collectors.joining("\n"));
    }

    private String title(String task) {
        if (task == null || task.isBlank()) {
            return "Optimized execution prompt";
        }
        String normalized = task.replaceAll("\\s+", " ").trim();
        return normalized.length() <= 80 ? normalized : normalized.substring(0, 80);
    }
}
