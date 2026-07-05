package com.agentinsight.promptoptimization.service;

import com.agentinsight.promptoptimization.model.PromptComparisonRequest;
import com.agentinsight.promptoptimization.model.PromptComparisonResponse;
import com.agentinsight.promptoptimization.model.PromptHistoryItem;
import com.agentinsight.promptoptimization.model.PromptOptimizationRequest;
import com.agentinsight.promptoptimization.model.PromptOptimizationResponse;
import com.agentinsight.promptoptimization.model.PromptReviewRequest;
import com.agentinsight.promptoptimization.model.PromptReviewResponse;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class PromptOptimizationService {
    private final PromptGenerationService generationService;
    private final PromptReviewService reviewService;
    private final PromptComparisonService comparisonService;
    private final PromptHistoryService historyService;

    public PromptOptimizationService(
        PromptGenerationService generationService,
        PromptReviewService reviewService,
        PromptComparisonService comparisonService,
        PromptHistoryService historyService
    ) {
        this.generationService = generationService;
        this.reviewService = reviewService;
        this.comparisonService = comparisonService;
        this.historyService = historyService;
    }

    public PromptOptimizationResponse generate(PromptOptimizationRequest request) {
        return generationService.generate(request);
    }

    public PromptReviewResponse review(PromptReviewRequest request) {
        return reviewService.review(request);
    }

    public PromptComparisonResponse compare(PromptComparisonRequest request) {
        return comparisonService.compare(request);
    }

    public List<PromptHistoryItem> history() {
        return historyService.list();
    }

    public Optional<PromptHistoryItem> historyItem(String id) {
        return historyService.get(id);
    }

    public void deleteHistoryItem(String id) {
        historyService.delete(id);
    }
}

