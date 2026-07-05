package com.agentinsight.contextrecommendation.scanner;

import java.nio.file.Path;
import java.util.List;

public record RepositoryScanResult(
    Path repositoryRoot,
    boolean available,
    List<RepositoryFile> files,
    List<RepositoryFile> ignoredCandidates,
    List<String> warnings
) {}

