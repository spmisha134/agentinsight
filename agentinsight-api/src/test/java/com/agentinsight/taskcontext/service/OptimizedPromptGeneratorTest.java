package com.agentinsight.taskcontext.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentinsight.taskcontext.model.AvoidedPath;
import com.agentinsight.taskcontext.model.FileRole;
import com.agentinsight.taskcontext.model.RecommendedFile;
import com.agentinsight.taskcontext.model.ScoreBreakdown;
import java.util.List;
import org.junit.jupiter.api.Test;

class OptimizedPromptGeneratorTest {
    @Test
    void promptContainsRequiredSectionsAndNoFileContents() {
        var prompt = new OptimizedPromptGenerator().generate(
            "Add expiry tracking",
            List.of(new RecommendedFile("src/main/java/inventory/FreezerItemService.java", FileRole.SOURCE, "matches", 0.9, score(), 100, 1, true)),
            List.of(new AvoidedPath("src/main/java/ocr/**", "unrelated", 0.7))
        );

        assertThat(prompt.body()).contains("Task:", "Read first:", "Do not inspect unless required:", "Deliverables:", "Validation:");
        assertThat(prompt.body()).contains("src/main/java/inventory/FreezerItemService.java");
        assertThat(prompt.body()).doesNotContain("class FreezerItemService");
    }

    private ScoreBreakdown score() {
        return new ScoreBreakdown(1, 0, 1, 0, 0, 0, 0, 0.9);
    }
}
