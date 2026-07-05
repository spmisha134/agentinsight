package com.agentinsight.promptoptimization.api;

import com.agentinsight.promptoptimization.model.PromptComparisonRequest;
import com.agentinsight.promptoptimization.model.PromptComparisonResponse;
import com.agentinsight.promptoptimization.model.PromptHistoryItem;
import com.agentinsight.promptoptimization.model.PromptOptimizationRequest;
import com.agentinsight.promptoptimization.model.PromptOptimizationResponse;
import com.agentinsight.promptoptimization.model.PromptReviewRequest;
import com.agentinsight.promptoptimization.model.PromptReviewResponse;
import com.agentinsight.promptoptimization.service.PromptOptimizationService;
import java.util.List;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/prompt-optimization")
public class PromptOptimizationController {
    private final PromptOptimizationService service;

    public PromptOptimizationController(PromptOptimizationService service) {
        this.service = service;
    }

    @PostMapping("/generate")
    public PromptOptimizationResponse generate(@RequestBody PromptOptimizationRequest request) {
        return service.generate(request);
    }

    @PostMapping("/review")
    public PromptReviewResponse review(@RequestBody PromptReviewRequest request) {
        return service.review(request);
    }

    @PostMapping("/compare")
    public PromptComparisonResponse compare(@RequestBody PromptComparisonRequest request) {
        return service.compare(request);
    }

    @GetMapping("/history")
    public List<PromptHistoryItem> history() {
        return service.history();
    }

    @GetMapping("/history/{id}")
    public PromptHistoryItem historyItem(@PathVariable String id) {
        return service.historyItem(id).orElse(null);
    }

    @DeleteMapping("/history/{id}")
    public void deleteHistoryItem(@PathVariable String id) {
        service.deleteHistoryItem(id);
    }
}
