package com.agentinsight.contextrecommendation.service;

import com.agentinsight.contextrecommendation.model.RecommendationMode;
import org.springframework.stereotype.Component;

@Component
public class RecommendationModeSelector {
    public RecommendationMode select(boolean repositoryAvailable, boolean historicalDataAvailable) {
        if (repositoryAvailable && historicalDataAvailable) {
            return RecommendationMode.HYBRID;
        }
        if (repositoryAvailable) {
            return RecommendationMode.STATIC;
        }
        if (historicalDataAvailable) {
            return RecommendationMode.HISTORICAL;
        }
        return RecommendationMode.UNAVAILABLE;
    }
}

