package com.agentinsight.tokenwaste.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentinsight.tokenwaste.model.EvidenceQuality;
import com.agentinsight.tokenwaste.model.InstructionAnalysisRequest;
import com.agentinsight.tokenwaste.model.InstructionAnalysisResponse;
import com.agentinsight.tokenwaste.model.TokenWasteOverview;
import com.agentinsight.tokenwaste.model.TopWasteCause;
import com.agentinsight.tokenwaste.model.WasteCategory;
import com.agentinsight.tokenwaste.service.TokenWasteService;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class TokenWasteControllerTest {
    @Test
    void exposesSpecContractEndpoints() {
        TokenWasteController controller = new TokenWasteController(new FakeTokenWasteService());

        assertThat(controller.overview().totalSessionsAnalyzed()).isEqualTo(1);
        assertThat(controller.topCauses()).extracting(TopWasteCause::type).contains(WasteCategory.PROMPT_BLOAT);
        assertThat(controller.analyzeInstruction(new InstructionAnalysisRequest("fix it", "", "CODEX")).evidenceQuality()).isEqualTo(EvidenceQuality.LOW);
        assertThat(controller.export("session-1")).contains("Token Waste Report");
    }

    private static class FakeTokenWasteService extends TokenWasteService {
        FakeTokenWasteService() {
            super(null, null, null);
        }

        @Override
        public TokenWasteOverview overview() {
            return new TokenWasteOverview(1, 100, BigDecimal.ONE, 0.1, 0, 0, topCauses());
        }

        @Override
        public InstructionAnalysisResponse analyzeInstruction(InstructionAnalysisRequest request) {
            return new InstructionAnalysisResponse(EvidenceQuality.LOW, List.of(), List.of(), List.of());
        }

        @Override
        public List<TopWasteCause> topCauses() {
            return List.of(new TopWasteCause(WasteCategory.PROMPT_BLOAT, 100, BigDecimal.ONE, 1, "Reference stable instructions."));
        }

        @Override
        public Optional<String> exportMarkdown(String sessionId) {
            return Optional.of("# Token Waste Report");
        }
    }
}
