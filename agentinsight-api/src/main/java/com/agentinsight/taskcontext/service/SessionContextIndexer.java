package com.agentinsight.taskcontext.service;

import com.agentinsight.cost.service.CostCalculator;
import com.agentinsight.cost.service.PricingService;
import com.agentinsight.session.model.TokenUsage;
import com.agentinsight.source.sqlite.CodexStateRepository;
import com.agentinsight.taskcontext.model.ContextIndexingResult;
import com.agentinsight.taskcontext.model.SessionContextUsage;
import com.agentinsight.taskcontext.repository.SessionContextUsageRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class SessionContextIndexer {
    private final CodexStateRepository codexStateRepository;
    private final SessionContextUsageRepository usageRepository;
    private final RolloutContextExtractor extractor;
    private final RepositoryResolver repositoryResolver;
    private final CostCalculator costCalculator;
    private final PricingService pricingService;
    private final TaskClassificationService taskClassificationService;

    public SessionContextIndexer(
        CodexStateRepository codexStateRepository,
        SessionContextUsageRepository usageRepository,
        RolloutContextExtractor extractor,
        RepositoryResolver repositoryResolver,
        CostCalculator costCalculator,
        PricingService pricingService,
        TaskClassificationService taskClassificationService
    ) {
        this.codexStateRepository = codexStateRepository;
        this.usageRepository = usageRepository;
        this.extractor = extractor;
        this.repositoryResolver = repositoryResolver;
        this.costCalculator = costCalculator;
        this.pricingService = pricingService;
        this.taskClassificationService = taskClassificationService;
    }

    public ContextIndexingResult indexAll() {
        return index(codexStateRepository.findThreads(), false);
    }

    public ContextIndexingResult indexIncremental() {
        return index(codexStateRepository.findThreads(), true);
    }

    ContextIndexingResult index(List<CodexStateRepository.RawThread> threads, boolean incremental) {
        int indexed = 0;
        int skipped = 0;
        int failed = 0;
        for (CodexStateRepository.RawThread thread : threads) {
            if (incremental && usageRepository.existsBySessionId(thread.id())) {
                skipped++;
                continue;
            }
            try {
                usageRepository.save(toUsage(thread, extractor.extract(thread.rolloutPath())));
                indexed++;
            } catch (Exception e) {
                failed++;
            }
        }
        return new ContextIndexingResult(indexed, skipped, failed);
    }

    private SessionContextUsage toUsage(CodexStateRepository.RawThread thread, SessionContextExtraction extraction) {
        TokenUsage tokenUsage = extraction.tokenUsage();
        long inputTokens = tokenUsage == null ? 0 : tokenUsage.inputTokens();
        long outputTokens = tokenUsage == null ? 0 : tokenUsage.outputTokens() + tokenUsage.reasoningOutputTokens();
        long cachedTokens = tokenUsage == null ? 0 : tokenUsage.cachedInputTokens();
        BigDecimal estimatedCost = tokenUsage == null ? null : costCalculator.calculate(tokenUsage, pricingService.pricingFor(thread.model())).totalCost();
        String repositoryId = repositoryResolver.resolve(thread);
        String prompt = extraction.prompt().isBlank() ? thread.title() : extraction.prompt();
        var classification = taskClassificationService.classify(repositoryId, prompt);
        long now = System.currentTimeMillis();
        return new SessionContextUsage(
            UUID.nameUUIDFromBytes(("session-context-usage:" + thread.id()).getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString(),
            thread.id(),
            repositoryId,
            "CODEX",
            thread.model(),
            classification.taskType().value(),
            prompt,
            extraction.promptKeywords(),
            extraction.filesRead(),
            extraction.filesModified(),
            extraction.filesSearched(),
            extraction.commands(),
            inputTokens,
            outputTokens,
            cachedTokens,
            estimatedCost,
            extraction.outcome(),
            thread.createdAtMs(),
            thread.updatedAtMs(),
            now,
            now
        );
    }
}
