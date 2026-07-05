package com.agentinsight.tokenwaste.service;

import com.agentinsight.agentsessionreplay.model.ReplaySession;
import com.agentinsight.contextrecommendation.model.ContextRecommendationResponse;
import com.agentinsight.session.model.SessionSummary;
import java.util.List;
import java.util.Optional;

record TokenWasteEvidence(
    SessionSummary session,
    Optional<ReplaySession> replay,
    Optional<ContextRecommendationResponse> contextRecommendation,
    String promptText,
    List<String> loadedPaths,
    List<String> repeatedPaths,
    long inputTokens,
    long outputTokens,
    long cachedTokens,
    List<String> warnings
) {}
