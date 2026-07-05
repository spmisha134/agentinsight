package com.agentinsight.promptoptimization.model;

public record PromptIssue(
    PromptIssueType type,
    String message,
    String recommendation
) {}

