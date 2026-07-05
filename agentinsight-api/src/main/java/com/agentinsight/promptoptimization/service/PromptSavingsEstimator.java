package com.agentinsight.promptoptimization.service;

import org.springframework.stereotype.Component;

@Component
public class PromptSavingsEstimator {
    public int estimate(int contextReduction, int contextToReadCount, int contextToAvoidCount) {
        int estimate = contextReduction;
        estimate += Math.min(12, contextToAvoidCount * 2);
        estimate -= Math.max(0, contextToReadCount - 12);
        return Math.max(0, Math.min(95, estimate));
    }
}

