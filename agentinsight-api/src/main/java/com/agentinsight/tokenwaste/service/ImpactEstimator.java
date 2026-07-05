package com.agentinsight.tokenwaste.service;

import com.agentinsight.tokenwaste.model.EvidenceQuality;
import com.agentinsight.tokenwaste.model.ImpactEstimate;
import com.agentinsight.tokenwaste.model.WasteCause;
import java.math.BigDecimal;
import java.math.RoundingMode;
import org.springframework.stereotype.Service;

@Service
public class ImpactEstimator {
    public ImpactEstimate forCause(WasteCause cause, long totalTokens) {
        double reduction = totalTokens <= 0 ? 0.0 : (cause.estimatedWasteTokens() * 100.0) / totalTokens;
        return new ImpactEstimate(
            cause.estimatedWasteTokens(),
            cause.estimatedCostImpact(),
            round(reduction),
            cause.confidence(),
            explanation(cause.confidence(), cause.estimatedWasteTokens(), totalTokens)
        );
    }

    public BigDecimal proportionalCost(BigDecimal totalCost, long tokenShare, long totalTokens) {
        if (totalCost == null || totalTokens <= 0 || tokenShare <= 0) {
            return BigDecimal.ZERO;
        }
        return totalCost.multiply(BigDecimal.valueOf(tokenShare))
            .divide(BigDecimal.valueOf(totalTokens), 6, RoundingMode.HALF_UP);
    }

    private String explanation(EvidenceQuality quality, long estimatedTokens, long totalTokens) {
        if (quality == EvidenceQuality.HIGH) {
            return "Estimated from token usage plus a directly measurable context baseline.";
        }
        if (quality == EvidenceQuality.MEDIUM) {
            return "Estimated from token usage and partial replay or prompt evidence.";
        }
        return "Estimated from static heuristics; treat this as a directional signal.";
    }

    private double round(double value) {
        return Math.round(value * 10.0) / 10.0;
    }
}
