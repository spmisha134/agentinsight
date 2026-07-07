package com.agentinsight.promptoptimization.service;

import com.agentinsight.contextrecommendation.model.ContextRecommendationItem;
import com.agentinsight.contextrecommendation.model.ContextRecommendationResponse;
import com.agentinsight.contextrecommendation.model.RecommendationMode;
import com.agentinsight.promptoptimization.builder.GenericPromptBuilder;
import com.agentinsight.promptoptimization.builder.PromptBuildContext;
import com.agentinsight.promptoptimization.builder.PromptBuilder;
import com.agentinsight.promptoptimization.model.PromptOptimizationRequest;
import com.agentinsight.promptoptimization.model.PromptOptimizationResponse;
import com.agentinsight.promptoptimization.model.TargetAgent;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class PromptGenerationService {
    private final ContextRecommendationClient contextClient;
    private final PromptSavingsEstimator savingsEstimator;
    private final PromptHistoryService historyService;
    private final EnumMap<TargetAgent, PromptBuilder> builders = new EnumMap<>(TargetAgent.class);

    public PromptGenerationService(
        ContextRecommendationClient contextClient,
        List<PromptBuilder> promptBuilders,
        PromptSavingsEstimator savingsEstimator,
        PromptHistoryService historyService
    ) {
        this.contextClient = contextClient;
        this.savingsEstimator = savingsEstimator;
        this.historyService = historyService;
        promptBuilders.forEach(builder -> builders.put(builder.targetAgent(), builder));
    }

    public PromptOptimizationResponse generate(PromptOptimizationRequest request) {
        List<String> warnings = new ArrayList<>();
        if (request.task() == null || request.task().isBlank()) {
            warnings.add("Task description is empty; generated prompt may be too broad.");
        }
        if (request.specPath() == null || request.specPath().isBlank()) {
            warnings.add("No requirements path provided.");
        }
        Optional<ContextRecommendationResponse> context = contextClient.recommendations(request);
        if (context.isEmpty()) {
            warnings.add("Context recommendations are unavailable; generated prompt uses task and requirements inputs only.");
        }
        List<String> contextToRead = context
            .map(response -> response.recommendedItems().stream().map(ContextRecommendationItem::path).limit(limit(request)).toList())
            .orElseGet(() -> fallbackContext(request));
        List<String> contextToAvoid = context
            .map(response -> response.ignoredItems().stream().map(ContextRecommendationItem::path).limit(Math.max(3, limit(request) / 2)).toList())
            .orElse(List.of());
        PromptBuilder builder = builders.getOrDefault(request.targetAgent(), builders.get(TargetAgent.GENERIC));
        if (builder == null) {
            builder = new GenericPromptBuilder();
        }
        String prompt = builder.build(new PromptBuildContext(request, contextToRead, contextToAvoid));
        int reduction = context
            .map(response -> savingsEstimator.estimate(response.estimatedTokenReduction(), contextToRead.size(), contextToAvoid.size()))
            .orElse(0);
        RecommendationMode recommendationMode = context.map(ContextRecommendationResponse::mode).orElse(null);
        PromptOptimizationResponse response = new PromptOptimizationResponse(
            request.targetAgent(),
            request.sizeMode(),
            context.isPresent(),
            recommendationMode,
            reduction,
            prompt,
            contextToRead,
            contextToAvoid,
            List.copyOf(warnings)
        );
        try {
            historyService.save(request, response);
        } catch (Exception e) {
            warnings.add("Prompt history is unavailable; prompt was generated without saving history.");
            response = new PromptOptimizationResponse(
                response.targetAgent(),
                response.sizeMode(),
                response.usedContextRecommendations(),
                response.contextRecommendationMode(),
                response.estimatedTokenReduction(),
                response.prompt(),
                response.contextToRead(),
                response.contextToAvoid(),
                List.copyOf(warnings)
            );
        }
        return response;
    }

    private List<String> fallbackContext(PromptOptimizationRequest request) {
        List<String> context = new ArrayList<>();
        if (request.targetAgent() == TargetAgent.GEMINI) {
            context.add("GEMINI.md");
        }
        if (request.targetAgent() == TargetAgent.CODEX) {
            context.add("AGENTS.md");
            context.add(".agents/skills");
        }
        if (request.specPath() != null && !request.specPath().isBlank()) {
            context.add(request.specPath());
        }
        return List.copyOf(context);
    }

    private int limit(PromptOptimizationRequest request) {
        return switch (request.sizeMode()) {
            case MINIMAL -> 5;
            case BALANCED -> 12;
            case DETAILED -> 25;
        };
    }
}
