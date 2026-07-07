package com.agentinsight.mcp.api;

import com.agentinsight.mcp.model.McpModels.RecentSessionsResponse;
import com.agentinsight.mcp.model.McpModels.RecommendContextRequest;
import com.agentinsight.mcp.model.McpModels.RecommendContextResponse;
import com.agentinsight.mcp.model.McpModels.RepositorySummaryResponse;
import com.agentinsight.mcp.model.McpModels.SearchSessionsResponse;
import com.agentinsight.mcp.model.McpModels.SessionDetailResponse;
import com.agentinsight.mcp.model.McpModels.TokenUsageResponse;
import com.agentinsight.mcp.service.McpFacadeService;
import com.agentinsight.taskcontext.api.TaskContextAnalyzerController.ApiError;
import com.agentinsight.taskcontext.api.TaskContextAnalyzerController.ErrorResponse;
import com.agentinsight.taskcontext.service.TaskContextAnalyzerException;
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
@RequestMapping("/api/mcp")
public class McpController {
    private final McpFacadeService service;

    public McpController(McpFacadeService service) {
        this.service = service;
    }

    @GetMapping("/sessions/recent")
    public RecentSessionsResponse recentSessions(@RequestParam(defaultValue = "10") int limit) {
        return service.recentSessions(limit);
    }

    @GetMapping("/sessions/{sessionId}")
    public ResponseEntity<SessionDetailResponse> session(@PathVariable String sessionId) {
        return service.session(sessionId)
            .map(ResponseEntity::ok)
            .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/sessions/search")
    public SearchSessionsResponse searchSessions(@RequestParam(defaultValue = "") String q, @RequestParam(defaultValue = "10") int limit) {
        return service.searchSessions(q, limit);
    }

    @GetMapping("/analytics/tokens")
    public TokenUsageResponse tokenUsage() {
        return service.tokenUsage();
    }

    @GetMapping("/repos/{repo}/summary")
    public ResponseEntity<RepositorySummaryResponse> repositorySummary(@PathVariable String repo) {
        return service.repositorySummary(repo)
            .map(ResponseEntity::ok)
            .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping("/context/recommend")
    public RecommendContextResponse recommendContext(@RequestBody RecommendContextRequest request) {
        return service.recommendContext(request);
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
}
