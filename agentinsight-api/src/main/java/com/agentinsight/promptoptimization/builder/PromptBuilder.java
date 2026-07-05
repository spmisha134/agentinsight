package com.agentinsight.promptoptimization.builder;

import com.agentinsight.promptoptimization.model.TargetAgent;

public interface PromptBuilder {
    TargetAgent targetAgent();

    String build(PromptBuildContext context);
}

