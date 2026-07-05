package com.agentinsight.contextrecommendation.service;

import org.springframework.stereotype.Component;

@Component
public class ContextReductionEstimator {
    public int estimate(int totalFiles, int recommendedFiles, int ignoredFiles) {
        if (totalFiles <= 0) {
            return 0;
        }
        int retained = Math.max(1, recommendedFiles);
        int avoidable = Math.max(ignoredFiles, totalFiles - retained);
        int percent = (int) Math.round((avoidable * 100.0) / totalFiles);
        return Math.max(0, Math.min(95, percent));
    }
}

