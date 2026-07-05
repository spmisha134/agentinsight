package com.agentinsight.promptoptimization.builder;

import com.agentinsight.promptoptimization.model.TargetAgent;
import org.springframework.stereotype.Component;

@Component
public class ClaudePromptBuilder extends AbstractPromptBuilder {
    @Override
    public TargetAgent targetAgent() {
        return TargetAgent.CLAUDE;
    }

    @Override
    public String build(PromptBuildContext context) {
        return bySize(
            context,
            "Follow project instructions and keep context focused.",
            "Follow project instructions and use only the relevant context below.",
            "Specification"
        );
    }
}

