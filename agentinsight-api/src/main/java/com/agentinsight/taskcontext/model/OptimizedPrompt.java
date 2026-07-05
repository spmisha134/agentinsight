package com.agentinsight.taskcontext.model;

import java.util.List;

public record OptimizedPrompt(
    String title,
    String body,
    Sections sections
) {
    public record Sections(
        String task,
        List<String> contextToRead,
        List<String> contextToAvoid,
        List<String> requirements,
        List<String> constraints,
        List<String> deliverables,
        List<String> validation
    ) {}
}
