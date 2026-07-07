package com.agentinsight.mcp.api;

import com.agentinsight.health.service.HealthService;
import com.agentinsight.mcp.model.McpHealthResponse;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/mcp")
public class McpHealthController {
    private static final List<String> DEFAULT_TOOLSETS = List.of("context", "analytics", "recommend");

    private final HealthService healthService;

    public McpHealthController(HealthService healthService) {
        this.healthService = healthService;
    }

    @GetMapping("/health")
    public ResponseEntity<McpHealthResponse> health() {
        var health = healthService.health();
        boolean ready = "UP".equals(health.status());
        var response = new McpHealthResponse(
            ready ? "ok" : "down",
            true,
            health.status(),
            health.checks(),
            DEFAULT_TOOLSETS
        );
        return ready
            ? ResponseEntity.ok(response)
            : ResponseEntity.status(503).body(response);
    }
}
