package com.agentinsight.contextrecommendation.model;

import java.util.List;

public record DependencyInsightsResponse(
    RecommendationMode mode,
    List<DependencyNode> nodes,
    List<DependencyEdge> edges,
    List<String> warnings
) {}

