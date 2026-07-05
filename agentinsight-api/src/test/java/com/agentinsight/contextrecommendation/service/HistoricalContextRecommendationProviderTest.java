package com.agentinsight.contextrecommendation.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentinsight.config.AgentInsightProperties;
import com.agentinsight.contextrecommendation.model.RecommendationMode;
import com.agentinsight.source.sqlite.CodexStateRepository;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

class HistoricalContextRecommendationProviderTest {
    @Test
    void emptyHistoryReturnsEmptySimilarTasksWithoutFailure() {
        HistoricalContextRecommendationProvider provider = new HistoricalContextRecommendationProvider(new FakeRepository(List.of()));

        var response = provider.similarTasks(RecommendationMode.STATIC, "context recommendation");

        assertThat(response.historicalDataAvailable()).isFalse();
        assertThat(response.similarTasks()).isEmpty();
        assertThat(response.message()).contains("Static repository recommendations are being used");
    }

    private static class FakeRepository extends CodexStateRepository {
        private final List<RawThread> threads;

        FakeRepository(List<RawThread> threads) {
            super(new AgentInsightProperties(Path.of("missing"), Path.of("missing"), Path.of("missing/agentinsight.sqlite")));
            this.threads = threads;
        }

        @Override
        public List<RawThread> findThreads() {
            return threads;
        }
    }
}
