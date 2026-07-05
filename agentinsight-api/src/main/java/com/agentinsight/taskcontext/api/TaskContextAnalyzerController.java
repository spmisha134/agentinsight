package com.agentinsight.taskcontext.api;

import com.agentinsight.taskcontext.model.AvoidedPath;
import com.agentinsight.taskcontext.model.ContextRecommendation;
import com.agentinsight.taskcontext.model.FeedbackType;
import com.agentinsight.taskcontext.model.OptimizedPrompt;
import com.agentinsight.taskcontext.model.RecommendedFile;
import com.agentinsight.taskcontext.model.TaskClassification;
import com.agentinsight.taskcontext.model.TokenEstimate;
import com.agentinsight.taskcontext.service.AnalyzeOptions;
import com.agentinsight.taskcontext.service.ContextIndexingJob;
import com.agentinsight.taskcontext.service.ContextPattern;
import com.agentinsight.taskcontext.service.ContextRecommendationEngine;
import com.agentinsight.taskcontext.service.TaskContextAnalyzerException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/task-context-analyzer")
public class TaskContextAnalyzerController {
    private final ContextRecommendationEngine engine;
    private final ContextIndexingJob indexingJob;

    public TaskContextAnalyzerController(ContextRecommendationEngine engine, ContextIndexingJob indexingJob) {
        this.engine = engine;
        this.indexingJob = indexingJob;
    }

    @PostMapping("/analyze")
    public AnalyzeResponse analyze(@Valid @RequestBody AnalyzeRequest request) {
        AnalyzeOptions options = request.options() == null
            ? AnalyzeOptions.defaults()
            : new AnalyzeOptions(
                valueOrDefault(request.options().maxFiles(), 12),
                valueOrDefault(request.options().maxEstimatedTokens(), 12_000),
                request.options().includeTests() == null || request.options().includeTests(),
                request.options().includeDocs() == null || request.options().includeDocs(),
                request.options().includePrompt() == null || request.options().includePrompt()
            );
        return toResponse(engine.analyze(request.repositoryId(), request.task(), options));
    }

    @GetMapping("/recommendations/{recommendationId}")
    public AnalyzeResponse recommendation(@PathVariable String recommendationId) {
        return toResponse(engine.getRecommendation(recommendationId));
    }

    @PostMapping("/recommendations/{recommendationId}/feedback")
    public Map<String, String> feedback(@PathVariable String recommendationId, @Valid @RequestBody FeedbackRequest request) {
        engine.submitFeedback(recommendationId, request.filePath(), FeedbackType.fromValue(request.feedbackType()), request.comment());
        return Map.of("status", "accepted");
    }

    @GetMapping("/repositories/{repositoryId}/context-patterns")
    public ContextPatternsResponse contextPatterns(
        @PathVariable String repositoryId,
        @RequestParam(required = false) String taskType,
        @RequestParam(required = false) String domain,
        @RequestParam(defaultValue = "20") int limit
    ) {
        return new ContextPatternsResponse(repositoryId, engine.patterns(repositoryId, taskType, domain, limit));
    }

    @PostMapping("/repositories/{repositoryId}/reindex")
    public Map<String, Object> reindex(@PathVariable String repositoryId, @RequestBody(required = false) ReindexRequest request) {
        var result = request != null && "full".equalsIgnoreCase(request.mode()) ? indexingJob.backfill() : indexingJob.incremental();
        return Map.of("status", "started", "jobId", "local-" + System.currentTimeMillis(), "result", result);
    }

    @ExceptionHandler(TaskContextAnalyzerException.class)
    public ResponseEntity<ErrorResponse> handleTaskContextError(TaskContextAnalyzerException error) {
        HttpStatus status = switch (error.code()) {
            case "REPOSITORY_NOT_FOUND", "RECOMMENDATION_NOT_FOUND" -> HttpStatus.NOT_FOUND;
            case "INVALID_TASK", "MAX_TOKEN_BUDGET_TOO_SMALL" -> HttpStatus.BAD_REQUEST;
            default -> HttpStatus.INTERNAL_SERVER_ERROR;
        };
        return ResponseEntity.status(status).body(new ErrorResponse(new ApiError(error.code(), error.getMessage())));
    }

    @ExceptionHandler({IllegalArgumentException.class, org.springframework.web.bind.MethodArgumentNotValidException.class})
    public ResponseEntity<ErrorResponse> handleValidation(Exception error) {
        return ResponseEntity.badRequest().body(new ErrorResponse(new ApiError("INVALID_TASK", error.getMessage())));
    }

    private AnalyzeResponse toResponse(ContextRecommendation recommendation) {
        return new AnalyzeResponse(
            recommendation.id(),
            toClassification(recommendation.classification()),
            recommendation.recommendedFiles().stream().map(this::toRecommendedFile).toList(),
            recommendation.avoidedPaths(),
            recommendation.tokenEstimate(),
            new PromptResponse(recommendation.optimizedPrompt().title(), recommendation.optimizedPrompt().body(), recommendation.optimizedPrompt().sections())
        );
    }

    private ClassificationResponse toClassification(TaskClassification classification) {
        return new ClassificationResponse(
            classification.taskType().value(),
            classification.taskTypeConfidence(),
            classification.domainCandidates(),
            classification.extractedKeywords()
        );
    }

    private RecommendedFileResponse toRecommendedFile(RecommendedFile file) {
        return new RecommendedFileResponse(
            file.path(),
            file.role().value(),
            file.reason(),
            file.confidence(),
            file.estimatedTokens(),
            file.historicalSupportCount(),
            file.required(),
            file.scoreBreakdown()
        );
    }

    private int valueOrDefault(Integer value, int fallback) {
        return value == null ? fallback : value;
    }

    public record AnalyzeRequest(String repositoryId, @NotBlank String task, AnalyzeOptionsRequest options) {}
    public record AnalyzeOptionsRequest(Integer maxFiles, Integer maxEstimatedTokens, Boolean includeTests, Boolean includeDocs, Boolean includePrompt) {}
    public record FeedbackRequest(String filePath, @NotBlank String feedbackType, String comment) {}
    public record ReindexRequest(String mode) {}
    public record AnalyzeResponse(
        String recommendationId,
        ClassificationResponse classification,
        List<RecommendedFileResponse> recommendedFiles,
        List<AvoidedPath> avoidedPaths,
        TokenEstimate tokenEstimate,
        PromptResponse optimizedPrompt
    ) {}
    public record ClassificationResponse(String taskType, double confidence, List<?> domainCandidates, List<String> extractedKeywords) {}
    public record RecommendedFileResponse(String path, String role, String reason, double confidence, int estimatedTokens, int historicalSupportCount, boolean required, Object scoreBreakdown) {}
    public record PromptResponse(String title, String body, OptimizedPrompt.Sections sections) {}
    public record ContextPatternsResponse(String repositoryId, List<ContextPattern> patterns) {}
    public record ErrorResponse(ApiError error) {}
    public record ApiError(String code, String message) {}
}
