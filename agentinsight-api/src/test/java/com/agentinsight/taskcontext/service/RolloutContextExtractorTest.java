package com.agentinsight.taskcontext.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentinsight.taskcontext.model.FileInteractionAction;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RolloutContextExtractorTest {
    @TempDir
    Path tempDir;

    private final RolloutContextExtractor extractor = new RolloutContextExtractor();

    @Test
    void mapsRolloutEventsToContextInteractions() throws Exception {
        Path rollout = tempDir.resolve("rollout.jsonl");
        Files.writeString(rollout, """
            {"type":"message","payload":{"role":"user","content":"Add expiry tracking to src/main/java/inventory/FreezerItem.java"}}
            {"type":"tool_call","payload":{"tool_name":"read","arguments":{"path":"src/main/java/inventory/FreezerItem.java"},"timestamp":"2026-06-04T10:00:00Z"}}
            {"type":"tool_call","payload":{"tool_name":"search","arguments":{"cmd":"rg expiry src/main/java/inventory src/test/java/inventory"},"timestamp":"2026-06-04T10:00:01Z"}}
            {"type":"tool_call","payload":{"tool_name":"apply_patch","arguments":{"cmd":"apply_patch src/main/java/inventory/FreezerItemService.java"},"timestamp":"2026-06-04T10:00:02Z"}}
            {"payload":{"info":{"total_token_usage":{"input_tokens":1000,"cached_input_tokens":200,"output_tokens":300,"reasoning_output_tokens":50,"total_tokens":1350}}}}
            """);

        SessionContextExtraction result = extractor.extract(rollout.toString());

        assertThat(result.prompt()).contains("expiry tracking");
        assertThat(result.promptKeywords()).contains("expiry", "tracking", "freezeritem");
        assertThat(result.filesRead())
            .anySatisfy(file -> {
                assertThat(file.path()).isEqualTo("src/main/java/inventory/FreezerItem.java");
                assertThat(file.action()).isEqualTo(FileInteractionAction.READ);
            });
        assertThat(result.filesSearched())
            .extracting("path")
            .contains("src/main/java/inventory", "src/test/java/inventory");
        assertThat(result.filesModified())
            .anySatisfy(file -> {
                assertThat(file.path()).isEqualTo("src/main/java/inventory/FreezerItemService.java");
                assertThat(file.action()).isEqualTo(FileInteractionAction.MODIFY);
            });
        assertThat(result.commands()).contains("rg expiry src/main/java/inventory src/test/java/inventory");
        assertThat(result.tokenUsage().inputTokens()).isEqualTo(1000);
        assertThat(result.tokenUsage().cachedInputTokens()).isEqualTo(200);
        assertThat(result.tokenUsage().outputTokens() + result.tokenUsage().reasoningOutputTokens()).isEqualTo(350);
    }
}
