package com.agentinsight.promptoptimization.builder;

import com.agentinsight.promptoptimization.model.PromptOptimizationRequest;
import java.util.List;

public record PromptBuildContext(
    PromptOptimizationRequest request,
    List<String> contextToRead,
    List<String> contextToAvoid
) {}

