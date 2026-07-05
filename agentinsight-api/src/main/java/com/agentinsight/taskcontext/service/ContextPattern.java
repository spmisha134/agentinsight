package com.agentinsight.taskcontext.service;

import java.util.List;

public record ContextPattern(
    String taskType,
    String domain,
    List<CommonFile> commonFiles,
    List<String> usuallyUnnecessaryPaths
) {
    public record CommonFile(String path, int supportCount, double averageUsefulnessScore) {}
}
