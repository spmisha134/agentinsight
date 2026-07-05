package com.agentinsight.promptoptimization.builder;

import com.agentinsight.promptoptimization.model.TargetAgent;
import org.springframework.stereotype.Component;

@Component
public class CodexPromptBuilder extends AbstractPromptBuilder {
    @Override
    public TargetAgent targetAgent() {
        return TargetAgent.CODEX;
    }

    @Override
    public String build(PromptBuildContext context) {
        return bySize(
            context,
            "Use repository instructions and relevant .agents guidance.",
            "Use repository instructions and relevant .agents guidance.",
            "Source of truth"
        );
    }
}

