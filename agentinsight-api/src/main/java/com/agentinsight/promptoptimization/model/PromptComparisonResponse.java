package com.agentinsight.promptoptimization.model;

import java.util.List;

public record PromptComparisonResponse(
    String winner,
    int promptAScore,
    int promptBScore,
    List<String> reasons
) {}

