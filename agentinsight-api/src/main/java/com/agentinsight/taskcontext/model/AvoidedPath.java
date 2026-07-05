package com.agentinsight.taskcontext.model;

public record AvoidedPath(
    String path,
    String reason,
    double confidence
) {}
