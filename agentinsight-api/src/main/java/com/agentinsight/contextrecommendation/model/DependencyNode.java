package com.agentinsight.contextrecommendation.model;

public record DependencyNode(
    String path,
    ContextItemType type
) {}

