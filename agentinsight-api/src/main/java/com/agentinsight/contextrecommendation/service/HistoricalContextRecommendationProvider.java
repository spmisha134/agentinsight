package com.agentinsight.contextrecommendation.service;

import com.agentinsight.contextrecommendation.model.RecommendationMode;
import com.agentinsight.contextrecommendation.model.SimilarTaskItem;
import com.agentinsight.contextrecommendation.model.SimilarTaskResponse;
import com.agentinsight.source.sqlite.CodexStateRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class HistoricalContextRecommendationProvider {
    private final CodexStateRepository repository;

    public HistoricalContextRecommendationProvider(CodexStateRepository repository) {
        this.repository = repository;
    }

    public boolean hasHistoricalData() {
        return !repository.findThreads().isEmpty();
    }

    public SimilarTaskResponse similarTasks(RecommendationMode mode, String task) {
        List<SimilarTaskItem> items = repository.findThreads().stream()
            .filter(thread -> task == null || task.isBlank() || matches(thread, task))
            .limit(5)
            .map(thread -> new SimilarTaskItem(
                thread.id(),
                blankToDefault(thread.title(), "Untitled session"),
                blankToDefault(thread.title(), "Historical Codex session"),
                List.of(),
                List.of(),
                thread.tokensUsed(),
                BigDecimal.ZERO,
                Instant.ofEpochMilli(thread.createdAtMs())
            ))
            .toList();
        boolean available = !repository.findThreads().isEmpty();
        String message = available
            ? "Historical task data is available."
            : "No historical task data available. Static repository recommendations are being used.";
        return new SimilarTaskResponse(mode, available, items, message);
    }

    private boolean matches(CodexStateRepository.RawThread thread, String task) {
        String title = thread.title() == null ? "" : thread.title().toLowerCase();
        for (String token : task.toLowerCase().split("[^a-z0-9]+")) {
            if (token.length() >= 3 && title.contains(token)) {
                return true;
            }
        }
        return false;
    }

    private String blankToDefault(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }
}

