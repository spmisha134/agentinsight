package com.agentinsight.promptoptimization.service;

import com.agentinsight.promptoptimization.model.PromptComparisonRequest;
import com.agentinsight.promptoptimization.model.PromptComparisonResponse;
import com.agentinsight.promptoptimization.model.PromptReviewRequest;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class PromptComparisonService {
    private final PromptReviewService reviewService;

    public PromptComparisonService(PromptReviewService reviewService) {
        this.reviewService = reviewService;
    }

    public PromptComparisonResponse compare(PromptComparisonRequest request) {
        int scoreA = reviewService.review(new PromptReviewRequest(request.promptA(), request.targetAgent(), request.repositoryId())).overallScore();
        int scoreB = reviewService.review(new PromptReviewRequest(request.promptB(), request.targetAgent(), request.repositoryId())).overallScore();
        List<String> reasons = new ArrayList<>();
        if (scoreA == scoreB) {
            reasons.add("Both prompts have similar clarity, guardrails, and validation coverage.");
        } else {
            reasons.add((scoreA > scoreB ? "Prompt A" : "Prompt B") + " has stronger clarity, scope, and validation coverage.");
        }
        if (length(request.promptA()) > length(request.promptB()) * 2) {
            reasons.add("Prompt A is much longer and may load unnecessary context.");
        }
        if (length(request.promptB()) > length(request.promptA()) * 2) {
            reasons.add("Prompt B is much longer and may load unnecessary context.");
        }
        return new PromptComparisonResponse(scoreA >= scoreB ? "A" : "B", scoreA, scoreB, List.copyOf(reasons));
    }

    private int length(String value) {
        return value == null ? 0 : value.length();
    }
}

