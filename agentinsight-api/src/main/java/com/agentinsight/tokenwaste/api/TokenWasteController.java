package com.agentinsight.tokenwaste.api;

import com.agentinsight.tokenwaste.model.InstructionAnalysisRequest;
import com.agentinsight.tokenwaste.model.InstructionAnalysisResponse;
import com.agentinsight.tokenwaste.model.RecommendedAction;
import com.agentinsight.tokenwaste.model.TokenWasteOverview;
import com.agentinsight.tokenwaste.model.TokenWasteReport;
import com.agentinsight.tokenwaste.model.TopWasteCause;
import com.agentinsight.tokenwaste.model.WasteTimelineEvent;
import com.agentinsight.tokenwaste.service.TokenWasteService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/token-waste")
public class TokenWasteController {
    private final TokenWasteService service;

    public TokenWasteController(TokenWasteService service) {
        this.service = service;
    }

    @GetMapping("/overview")
    public TokenWasteOverview overview() {
        return service.overview();
    }

    @GetMapping("/sessions/{sessionId}")
    public TokenWasteReport sessionReport(@PathVariable String sessionId) {
        return service.sessionReport(sessionId).orElse(null);
    }

    @PostMapping("/instruction/analyze")
    public InstructionAnalysisResponse analyzeInstruction(@RequestBody InstructionAnalysisRequest request) {
        return service.analyzeInstruction(request);
    }

    @GetMapping("/top-causes")
    public List<TopWasteCause> topCauses() {
        return service.topCauses();
    }

    @GetMapping("/recommendations")
    public List<RecommendedAction> recommendations() {
        return service.recommendations();
    }

    @GetMapping("/sessions/{sessionId}/timeline")
    public List<WasteTimelineEvent> timeline(@PathVariable String sessionId) {
        return service.timeline(sessionId);
    }

    @GetMapping(value = "/sessions/{sessionId}/export", produces = "text/markdown")
    public String export(@PathVariable String sessionId) {
        return service.exportMarkdown(sessionId).orElse("");
    }
}
