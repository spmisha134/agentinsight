package com.agentinsight.contextrecommendation.scanner;

import java.util.List;
import java.util.Set;

public record SpecificationScanResult(
    boolean requested,
    boolean found,
    List<RepositoryFile> files,
    Set<String> keywords,
    List<String> warnings
) {}

