package com.agentinsight.contextrecommendation.scanner;

import com.agentinsight.contextrecommendation.model.ContextItemType;

public record RepositoryFile(
    String path,
    ContextItemType type
) {}

