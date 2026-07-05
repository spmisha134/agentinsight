package com.agentinsight.contextrecommendation.model;

public record DependencyEdge(
    String from,
    String to,
    String relationship
) {}

