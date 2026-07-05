package com.agentinsight.taskcontext.model;

public record FileInteraction(
    String path,
    FileInteractionAction action,
    int count,
    Long firstSeenAt,
    Long lastSeenAt,
    Integer tokenEstimate
) {}
