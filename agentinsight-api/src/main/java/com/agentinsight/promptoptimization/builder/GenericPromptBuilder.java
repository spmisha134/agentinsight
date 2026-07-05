package com.agentinsight.promptoptimization.builder;

import com.agentinsight.promptoptimization.model.TargetAgent;
import org.springframework.stereotype.Component;

@Component
public class GenericPromptBuilder extends AbstractPromptBuilder {
    @Override
    public TargetAgent targetAgent() {
        return TargetAgent.GENERIC;
    }

    @Override
    public String build(PromptBuildContext context) {
        return bySize(
            context,
            "Follow the project instructions.",
            "Follow the project instructions.",
            "Specification"
        );
    }
}
