package com.agentinsight.contextrecommendation.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentinsight.contextrecommendation.model.ContextItemType;
import com.agentinsight.contextrecommendation.model.ContextRecommendationItem;
import com.agentinsight.contextrecommendation.model.ContextRecommendationResponse;
import com.agentinsight.contextrecommendation.model.RecommendationMode;
import com.agentinsight.contextrecommendation.model.RecommendationSource;
import java.util.List;
import org.junit.jupiter.api.Test;

class ContextRecommendationModelsTest {
    @Test
    void exposesRequiredEnumValuesAndResponseShape() {
        ContextRecommendationItem item = new ContextRecommendationItem(
            "specs/190-context-recommendation-engine-spec/requirements.md",
            ContextItemType.SPEC,
            RecommendationSource.SPECIFICATION,
            0.95,
            "Specification path matches the requested task."
        );
        ContextRecommendationResponse response = new ContextRecommendationResponse(
            RecommendationMode.STATIC,
            0.95,
            68,
            List.of(item),
            List.of(),
            List.of()
        );

        assertThat(RecommendationMode.values()).extracting(Enum::name)
            .containsExactly("STATIC", "HISTORICAL", "HYBRID", "UNAVAILABLE");
        assertThat(RecommendationSource.values()).extracting(Enum::name)
            .contains("REPOSITORY", "SPECIFICATION", "HISTORICAL", "HYBRID", "ARCHITECTURE_CONVENTION");
        assertThat(ContextItemType.values()).extracting(Enum::name)
            .contains("SPEC", "BACKEND_SOURCE", "FRONTEND_SOURCE", "TEST", "CONFIG", "DOC", "UNKNOWN");
        assertThat(response.recommendedItems()).containsExactly(item);
        assertThat(response.mode()).isEqualTo(RecommendationMode.STATIC);
    }
}

