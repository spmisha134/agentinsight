package com.agentinsight.contextrecommendation.api;

import com.agentinsight.contextrecommendation.model.ContextRecommendationOverview;
import com.agentinsight.contextrecommendation.model.ContextRecommendationResponse;
import com.agentinsight.contextrecommendation.model.DependencyInsightsResponse;
import com.agentinsight.contextrecommendation.model.SimilarTaskResponse;
import com.agentinsight.contextrecommendation.model.SpecPathOption;
import com.agentinsight.contextrecommendation.service.ContextRecommendationRequest;
import com.agentinsight.contextrecommendation.service.ContextRecommendationService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/context-recommendations")
public class ContextRecommendationController {
    private final ContextRecommendationService service;

    public ContextRecommendationController(ContextRecommendationService service) {
        this.service = service;
    }

    @GetMapping("/overview")
    public ContextRecommendationOverview overview(
        @RequestParam(required = false) String repositoryId,
        @RequestParam(required = false) String task,
        @RequestParam(required = false) String specPath
    ) {
        return service.overview(new ContextRecommendationRequest(repositoryId, task, specPath, 25));
    }

    @GetMapping
    public ContextRecommendationResponse recommendations(
        @RequestParam(required = false) String repositoryId,
        @RequestParam(required = false) String task,
        @RequestParam(required = false) String specPath,
        @RequestParam(defaultValue = "25") int limit
    ) {
        return service.recommendations(new ContextRecommendationRequest(repositoryId, task, specPath, limit));
    }

    @GetMapping("/similar-tasks")
    public SimilarTaskResponse similarTasks(
        @RequestParam(required = false) String repositoryId,
        @RequestParam(required = false) String task,
        @RequestParam(required = false) String specPath
    ) {
        return service.similarTasks(new ContextRecommendationRequest(repositoryId, task, specPath, 25));
    }

    @GetMapping("/dependencies")
    public DependencyInsightsResponse dependencies(
        @RequestParam(required = false) String repositoryId,
        @RequestParam(required = false) String task,
        @RequestParam(required = false) String specPath
    ) {
        return service.dependencies(new ContextRecommendationRequest(repositoryId, task, specPath, 25));
    }

    @GetMapping("/spec-paths")
    public List<SpecPathOption> specPaths(@RequestParam(required = false) String repositoryId) {
        return service.specPaths(repositoryId);
    }

    @PostMapping("/from-spec-file")
    public ContextRecommendationResponse fromSpecFile(
        @RequestParam(required = false) String task,
        @RequestParam(defaultValue = "25") int limit,
        @RequestParam("file") MultipartFile file
    ) throws java.io.IOException {
        return service.recommendationsFromSpecFile(task, file.getOriginalFilename(), new String(file.getBytes()), limit);
    }
}
