package com.agentinsight.tokenwaste.model;

public record InstructionAnalysisRequest(
    String instruction,
    String specPath,
    String targetAgent
) {}
