package com.agentinsight.tokenwaste.model;

import java.util.List;

public record WasteTimelineEvent(
    String id,
    int sequence,
    String eventType,
    String title,
    String relatedPath,
    Long totalTokens,
    List<WasteCategory> categories,
    String explanation
) {
    public WasteTimelineEvent {
        categories = categories == null ? List.of() : List.copyOf(categories);
    }
}
