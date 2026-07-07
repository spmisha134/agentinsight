package com.agentinsight.mcp.model;

import java.util.List;
import java.util.Map;

public record McpHealthResponse(
    String status,
    boolean readOnly,
    String apiStatus,
    Map<String, String> checks,
    List<String> defaultToolsets
) {}
