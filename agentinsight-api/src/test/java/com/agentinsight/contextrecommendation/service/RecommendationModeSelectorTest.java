package com.agentinsight.contextrecommendation.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentinsight.contextrecommendation.model.RecommendationMode;
import org.junit.jupiter.api.Test;

class RecommendationModeSelectorTest {
    private final RecommendationModeSelector selector = new RecommendationModeSelector();

    @Test
    void selectsStaticWhenRepositoryOnlyIsAvailable() {
        assertThat(selector.select(true, false)).isEqualTo(RecommendationMode.STATIC);
    }

    @Test
    void selectsHybridWhenRepositoryAndHistoryAreAvailable() {
        assertThat(selector.select(true, true)).isEqualTo(RecommendationMode.HYBRID);
    }

    @Test
    void selectsHistoricalWhenOnlyHistoryIsAvailable() {
        assertThat(selector.select(false, true)).isEqualTo(RecommendationMode.HISTORICAL);
    }

    @Test
    void selectsUnavailableWhenNoSourceIsAvailable() {
        assertThat(selector.select(false, false)).isEqualTo(RecommendationMode.UNAVAILABLE);
    }
}

