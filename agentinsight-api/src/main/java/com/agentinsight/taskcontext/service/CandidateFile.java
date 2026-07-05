package com.agentinsight.taskcontext.service;

import com.agentinsight.taskcontext.model.FileRole;

record CandidateFile(
    String path,
    FileRole role,
    int estimatedTokens,
    int historicalSupportCount,
    long lastSeenAtMs
) {}
