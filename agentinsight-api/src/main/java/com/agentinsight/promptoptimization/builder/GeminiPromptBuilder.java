package com.agentinsight.promptoptimization.builder;

import com.agentinsight.promptoptimization.model.TargetAgent;
import org.springframework.stereotype.Component;

@Component
public class GeminiPromptBuilder extends AbstractPromptBuilder {
    @Override
    public TargetAgent targetAgent() {
        return TargetAgent.GEMINI;
    }

    @Override
    public String build(PromptBuildContext context) {
        return bySize(
            context,
            "Read GEMINI.md.",
            "Read and follow GEMINI.md and all referenced project instructions.",
            "Source of truth"
        );
    }
}

