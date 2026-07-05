package com.agentinsight.taskcontext.service;

import com.agentinsight.taskcontext.model.FileRole;
import com.agentinsight.taskcontext.model.RecommendedFile;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class TokenBudgetAllocator {
    public List<RecommendedFile> allocate(List<RecommendedFile> scored, AnalyzeOptions options) {
        AnalyzeOptions normalized = options.normalized();
        List<RecommendedFile> ordered = scored.stream()
            .filter(file -> normalized.includeTests() || file.role() != FileRole.TEST)
            .filter(file -> normalized.includeDocs() || file.role() != FileRole.DOCUMENTATION)
            .sorted(Comparator.comparingDouble(RecommendedFile::confidence).reversed().thenComparing(RecommendedFile::path))
            .toList();
        List<RecommendedFile> selected = new ArrayList<>();
        int tokens = 0;
        for (RecommendedFile file : ordered) {
            if (selected.size() >= normalized.maxFiles()) {
                break;
            }
            if (!selected.isEmpty() && tokens + file.estimatedTokens() > normalized.maxEstimatedTokens()) {
                continue;
            }
            selected.add(file);
            tokens += file.estimatedTokens();
        }
        return List.copyOf(selected);
    }
}
