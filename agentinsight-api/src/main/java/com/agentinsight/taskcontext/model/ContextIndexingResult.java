package com.agentinsight.taskcontext.model;

public record ContextIndexingResult(
    int indexedSessions,
    int skippedSessions,
    int failedSessions
) {}
