package com.agentinsight.taskcontext.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentinsight.taskcontext.model.ContextRecommendation;
import com.agentinsight.taskcontext.model.DomainCandidate;
import com.agentinsight.taskcontext.model.FeedbackType;
import com.agentinsight.taskcontext.model.FileRole;
import com.agentinsight.taskcontext.model.OptimizedPrompt;
import com.agentinsight.taskcontext.model.RecommendationFeedback;
import com.agentinsight.taskcontext.model.RecommendedFile;
import com.agentinsight.taskcontext.model.ScoreBreakdown;
import com.agentinsight.taskcontext.model.TaskClassification;
import com.agentinsight.taskcontext.model.TaskType;
import com.agentinsight.taskcontext.model.TokenEstimate;
import com.agentinsight.taskcontext.service.AnalyzeOptions;
import com.agentinsight.taskcontext.service.ContextIndexingJob;
import com.agentinsight.taskcontext.service.ContextRecommendationEngine;
import java.util.List;
import org.junit.jupiter.api.Test;

class TaskContextAnalyzerControllerTest {
    @Test
    void exposesAnalyzeGetFeedbackPatternsAndReindexEndpoints() {
        TaskContextAnalyzerController controller = new TaskContextAnalyzerController(new FakeEngine(), new ContextIndexingJob(null) {
            @Override
            public com.agentinsight.taskcontext.model.ContextIndexingResult incremental() {
                return new com.agentinsight.taskcontext.model.ContextIndexingResult(1, 0, 0);
            }
        });

        var analyzed = controller.analyze(new TaskContextAnalyzerController.AnalyzeRequest("repo", "Add expiry tracking", null));
        assertThat(analyzed.recommendationId()).isEqualTo("rec-1");
        assertThat(analyzed.classification().taskType()).isEqualTo("feature");
        assertThat(controller.recommendation("rec-1").recommendedFiles()).hasSize(1);
        assertThat(controller.feedback("rec-1", new TaskContextAnalyzerController.FeedbackRequest("src/App.java", "useful", null))).containsEntry("status", "accepted");
        assertThat(controller.contextPatterns("repo", null, null, 20).patterns()).isEmpty();
        assertThat(controller.reindex("repo", new TaskContextAnalyzerController.ReindexRequest("incremental"))).containsEntry("status", "started");
    }

    private static class FakeEngine extends ContextRecommendationEngine {
        FakeEngine() {
            super(null, null, null, null, null, null, null, null, null, null, null, null);
        }

        @Override
        public ContextRecommendation analyze(String repositoryId, String task, AnalyzeOptions options) {
            return recommendation();
        }

        @Override
        public ContextRecommendation getRecommendation(String id) {
            return recommendation();
        }

        @Override
        public RecommendationFeedback submitFeedback(String recommendationId, String filePath, FeedbackType feedbackType, String comment) {
            return new RecommendationFeedback("fb-1", recommendationId, "repo", filePath, feedbackType, comment, 1);
        }

        @Override
        public List<com.agentinsight.taskcontext.service.ContextPattern> patterns(String repositoryId, String taskType, String domain, int limit) {
            return List.of();
        }

        private ContextRecommendation recommendation() {
            return new ContextRecommendation(
                "rec-1",
                "repo",
                "Add expiry tracking",
                new TaskClassification("class-1", "repo", "Add expiry tracking", TaskType.FEATURE, 0.86, List.of(new DomainCandidate("inventory", 0.9, List.of("expiry"), List.of())), List.of("expiry"), 1),
                List.of(new RecommendedFile("src/App.java", FileRole.SOURCE, "matches", 0.9, new ScoreBreakdown(1, 0, 1, 0, 0, 0, 0, 0.9), 100, 1, true)),
                List.of(),
                new OptimizedPrompt("Add expiry tracking", "Task:\nAdd expiry tracking", new OptimizedPrompt.Sections("Add expiry tracking", List.of("src/App.java"), List.of(), List.of(), List.of(), List.of(), List.of("test"))),
                new TokenEstimate(100, 1000, 90, null, null),
                1
            );
        }
    }
}
