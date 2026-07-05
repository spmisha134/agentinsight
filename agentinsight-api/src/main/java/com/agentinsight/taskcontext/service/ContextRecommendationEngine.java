package com.agentinsight.taskcontext.service;

import com.agentinsight.cost.service.CostCalculator;
import com.agentinsight.cost.service.PricingService;
import com.agentinsight.session.model.TokenUsage;
import com.agentinsight.taskcontext.model.AvoidedPath;
import com.agentinsight.taskcontext.model.ContextRecommendation;
import com.agentinsight.taskcontext.model.FeedbackType;
import com.agentinsight.taskcontext.model.FileRole;
import com.agentinsight.taskcontext.model.RecommendationFeedback;
import com.agentinsight.taskcontext.model.RecommendedFile;
import com.agentinsight.taskcontext.model.SessionContextUsage;
import com.agentinsight.taskcontext.model.TaskClassification;
import com.agentinsight.taskcontext.model.TokenEstimate;
import com.agentinsight.taskcontext.repository.ContextRecommendationRepository;
import com.agentinsight.taskcontext.repository.RecommendationFeedbackRepository;
import com.agentinsight.taskcontext.repository.SessionContextUsageRepository;
import com.agentinsight.taskcontext.repository.TaskClassificationRepository;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class ContextRecommendationEngine {
    private final TaskClassificationService classificationService;
    private final TaskClassificationRepository classificationRepository;
    private final CandidateFileProvider candidateFileProvider;
    private final FileScoringService scoringService;
    private final TokenBudgetAllocator tokenBudgetAllocator;
    private final AvoidedPathRecommender avoidedPathRecommender;
    private final OptimizedPromptGenerator promptGenerator;
    private final ContextRecommendationRepository recommendationRepository;
    private final RecommendationFeedbackRepository feedbackRepository;
    private final SessionContextUsageRepository usageRepository;
    private final CostCalculator costCalculator;
    private final PricingService pricingService;

    public ContextRecommendationEngine(
        TaskClassificationService classificationService,
        TaskClassificationRepository classificationRepository,
        CandidateFileProvider candidateFileProvider,
        FileScoringService scoringService,
        TokenBudgetAllocator tokenBudgetAllocator,
        AvoidedPathRecommender avoidedPathRecommender,
        OptimizedPromptGenerator promptGenerator,
        ContextRecommendationRepository recommendationRepository,
        RecommendationFeedbackRepository feedbackRepository,
        SessionContextUsageRepository usageRepository,
        CostCalculator costCalculator,
        PricingService pricingService
    ) {
        this.classificationService = classificationService;
        this.classificationRepository = classificationRepository;
        this.candidateFileProvider = candidateFileProvider;
        this.scoringService = scoringService;
        this.tokenBudgetAllocator = tokenBudgetAllocator;
        this.avoidedPathRecommender = avoidedPathRecommender;
        this.promptGenerator = promptGenerator;
        this.recommendationRepository = recommendationRepository;
        this.feedbackRepository = feedbackRepository;
        this.usageRepository = usageRepository;
        this.costCalculator = costCalculator;
        this.pricingService = pricingService;
    }

    public ContextRecommendation analyze(String repositoryId, String task, AnalyzeOptions options) {
        validateTask(task);
        validateRepository(repositoryId);
        AnalyzeOptions normalizedOptions = options == null ? AnalyzeOptions.defaults() : options.normalized();
        TaskClassification classification = classificationService.classify(repositoryId, task);
        List<RecommendationFeedback> feedback = feedbackRepository.findByRepositoryId(repositoryId);
        List<CandidateFile> candidates = withMissingFeedback(candidateFileProvider.candidates(repositoryId, classification.extractedKeywords()), feedback);
        List<RecommendedFile> scored = candidates.stream()
            .map(candidate -> scoringService.score(candidate, classification.extractedKeywords(), feedback))
            .sorted(Comparator.comparingDouble(RecommendedFile::confidence).reversed().thenComparing(RecommendedFile::path))
            .toList();
        List<RecommendedFile> selected = tokenBudgetAllocator.allocate(scored, normalizedOptions);
        List<AvoidedPath> avoided = avoidedPathRecommender.recommend(candidates, selected, classification.extractedKeywords());
        var prompt = normalizedOptions.includePrompt()
            ? promptGenerator.generate(task, selected, avoided)
            : promptGenerator.generate(task, selected, List.of());
        TokenEstimate tokenEstimate = tokenEstimate(repositoryId, selected);
        long now = System.currentTimeMillis();
        ContextRecommendation recommendation = new ContextRecommendation(
            "rec_" + UUID.nameUUIDFromBytes((repositoryId + ":" + task + ":" + now).getBytes(StandardCharsets.UTF_8)).toString(),
            repositoryId,
            task,
            classification,
            selected,
            avoided,
            prompt,
            tokenEstimate,
            now
        );
        recommendationRepository.save(recommendation);
        classificationRepository.save(classification);
        return recommendation;
    }

    public ContextRecommendation getRecommendation(String id) {
        return recommendationRepository.findById(id)
            .orElseThrow(() -> new TaskContextAnalyzerException("RECOMMENDATION_NOT_FOUND", "Recommendation " + id + " was not found."));
    }

    public RecommendationFeedback submitFeedback(String recommendationId, String filePath, FeedbackType feedbackType, String comment) {
        ContextRecommendation recommendation = getRecommendation(recommendationId);
        RecommendationFeedback feedback = new RecommendationFeedback(
            "fb_" + UUID.randomUUID(),
            recommendationId,
            recommendation.repositoryId(),
            sanitizePath(filePath),
            feedbackType,
            comment == null || comment.isBlank() ? null : comment.strip(),
            System.currentTimeMillis()
        );
        feedbackRepository.save(feedback);
        return feedback;
    }

    public List<ContextPattern> patterns(String repositoryId, String taskType, String domain, int limit) {
        validateRepository(repositoryId);
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (SessionContextUsage usage : usageRepository.findByRepositoryId(repositoryId, 1_000)) {
            if (taskType != null && !taskType.isBlank() && !usage.taskType().equals(taskType)) {
                continue;
            }
            usage.filesModified().forEach(file -> counts.merge(file.path(), file.count(), Integer::sum));
            usage.filesRead().forEach(file -> counts.merge(file.path(), file.count(), Integer::sum));
        }
        List<ContextPattern.CommonFile> commonFiles = counts.entrySet().stream()
            .sorted(Map.Entry.<String, Integer>comparingByValue().reversed().thenComparing(Map.Entry::getKey))
            .limit(Math.max(1, limit))
            .map(entry -> new ContextPattern.CommonFile(entry.getKey(), entry.getValue(), usefulness(repositoryId, entry.getKey())))
            .toList();
        return List.of(new ContextPattern(
            taskType == null || taskType.isBlank() ? "all" : taskType,
            domain == null || domain.isBlank() ? "all" : domain,
            commonFiles,
            List.of()
        ));
    }

    private List<CandidateFile> withMissingFeedback(List<CandidateFile> candidates, List<RecommendationFeedback> feedback) {
        Map<String, CandidateFile> byPath = new LinkedHashMap<>();
        candidates.forEach(candidate -> byPath.put(candidate.path(), candidate));
        for (RecommendationFeedback item : feedback) {
            if (item.feedbackType() == FeedbackType.MISSING_FILE && item.filePath() != null && !item.filePath().isBlank()) {
                byPath.putIfAbsent(item.filePath(), new CandidateFile(item.filePath(), FileRole.UNKNOWN, 600, 0, item.createdAtMs()));
            }
        }
        return List.copyOf(byPath.values());
    }

    private TokenEstimate tokenEstimate(String repositoryId, List<RecommendedFile> selected) {
        int recommendedTokens = selected.stream().mapToInt(RecommendedFile::estimatedTokens).sum();
        List<SessionContextUsage> history = repositoryId == null || repositoryId.isBlank()
            ? List.of()
            : usageRepository.findByRepositoryId(repositoryId, 500);
        Integer historicalAverage = history.isEmpty()
            ? null
            : (int) Math.round(history.stream().mapToLong(SessionContextUsage::totalInputTokens).average().orElse(0));
        Integer reduction = historicalAverage == null || historicalAverage == 0
            ? null
            : Math.max(0, (int) Math.round((1.0 - (recommendedTokens / (double) historicalAverage)) * 100.0));
        BigDecimal estimatedCost = costCalculator.calculate(new TokenUsage(recommendedTokens, 0, 0, 0, recommendedTokens), pricingService.pricingFor("default")).totalCost();
        BigDecimal savings = historicalAverage == null ? null : costCalculator.calculate(new TokenUsage(historicalAverage, 0, 0, 0, historicalAverage), pricingService.pricingFor("default")).totalCost().subtract(estimatedCost);
        return new TokenEstimate(recommendedTokens, historicalAverage, reduction, estimatedCost, savings);
    }

    private double usefulness(String repositoryId, String filePath) {
        List<RecommendationFeedback> feedback = feedbackRepository.findByRepositoryId(repositoryId);
        long useful = feedback.stream().filter(item -> filePath.equals(item.filePath()) && item.feedbackType() == FeedbackType.USEFUL).count();
        long negative = feedback.stream().filter(item -> filePath.equals(item.filePath()) && (item.feedbackType() == FeedbackType.NOT_USEFUL || item.feedbackType() == FeedbackType.INCORRECT_FILE)).count();
        long total = useful + negative;
        if (total == 0) {
            return 0.5;
        }
        return Math.round((useful / (double) total) * 100.0) / 100.0;
    }

    private void validateTask(String task) {
        if (task == null || task.isBlank() || task.length() > 8_000) {
            throw new TaskContextAnalyzerException("INVALID_TASK", "Task must be present and under 8000 characters.");
        }
    }

    private void validateRepository(String repositoryId) {
        if (repositoryId == null || repositoryId.isBlank()) {
            return;
        }
        if (repositoryId.contains("..")) {
            throw new TaskContextAnalyzerException("REPOSITORY_NOT_FOUND", "Repository path is invalid.");
        }
        boolean hasHistory = !usageRepository.findByRepositoryId(repositoryId, 1).isEmpty();
        if (hasHistory) {
            return;
        }
        try {
            Path path = Path.of(repositoryId).toAbsolutePath().normalize();
            if (!Files.isDirectory(path)) {
                throw new TaskContextAnalyzerException("REPOSITORY_NOT_FOUND", "Repository " + repositoryId + " was not found.");
            }
        } catch (TaskContextAnalyzerException e) {
            throw e;
        } catch (Exception e) {
            throw new TaskContextAnalyzerException("REPOSITORY_NOT_FOUND", "Repository " + repositoryId + " was not found.");
        }
    }

    private String sanitizePath(String filePath) {
        if (filePath == null || filePath.isBlank()) {
            return null;
        }
        String normalized = filePath.replace('\\', '/').strip();
        if (normalized.contains("..")) {
            throw new TaskContextAnalyzerException("INVALID_TASK", "Feedback file path is invalid.");
        }
        return normalized;
    }
}
