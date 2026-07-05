package com.agentinsight.taskcontext.model;

import java.util.List;

public record DomainCandidate(
    String name,
    double confidence,
    List<String> matchedKeywords,
    List<String> matchedPaths
) {}
