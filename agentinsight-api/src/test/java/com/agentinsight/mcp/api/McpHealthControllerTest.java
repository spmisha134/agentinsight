package com.agentinsight.mcp.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentinsight.config.AgentInsightProperties;
import com.agentinsight.health.service.HealthService;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.ResponseEntity;

class McpHealthControllerTest {
    @TempDir
    Path tempDir;

    @Test
    void returnsOkWhenAgentInsightIsHealthy() throws Exception {
        Path source = Files.createDirectory(tempDir.resolve("codex-source"));
        Path data = tempDir.resolve("agentinsight-data");
        var controller = new McpHealthController(new HealthService(new AgentInsightProperties(
            source,
            data,
            data.resolve("agentinsight.sqlite")
        )));

        var response = controller.health();

        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().status()).isEqualTo("ok");
        assertThat(response.getBody().readOnly()).isTrue();
        assertThat(response.getBody().defaultToolsets()).containsExactly("context", "analytics", "recommend");
    }

    @Test
    void returnsUnavailableWhenAgentInsightHealthIsDown() {
        Path data = tempDir.resolve("agentinsight-data");
        var controller = new McpHealthController(new HealthService(new AgentInsightProperties(
            tempDir.resolve("missing-source"),
            data,
            data.resolve("agentinsight.sqlite")
        )));

        ResponseEntity<?> response = controller.health();

        assertThat(response.getStatusCode().value()).isEqualTo(503);
    }
}
