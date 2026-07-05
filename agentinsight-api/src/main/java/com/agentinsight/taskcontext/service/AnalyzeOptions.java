package com.agentinsight.taskcontext.service;

public record AnalyzeOptions(
    int maxFiles,
    int maxEstimatedTokens,
    boolean includeTests,
    boolean includeDocs,
    boolean includePrompt
) {
    public static AnalyzeOptions defaults() {
        return new AnalyzeOptions(12, 12_000, true, true, true);
    }

    public AnalyzeOptions normalized() {
        return new AnalyzeOptions(
            maxFiles <= 0 ? 12 : Math.min(maxFiles, 50),
            maxEstimatedTokens <= 0 ? 12_000 : Math.min(maxEstimatedTokens, 100_000),
            includeTests,
            includeDocs,
            includePrompt
        );
    }
}
