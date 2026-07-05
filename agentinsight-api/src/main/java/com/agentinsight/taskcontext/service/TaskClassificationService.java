package com.agentinsight.taskcontext.service;

import com.agentinsight.taskcontext.model.TaskClassification;
import com.agentinsight.taskcontext.repository.TaskClassificationRepository;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class TaskClassificationService {
    private final KeywordExtractor keywordExtractor;
    private final TaskClassifier taskClassifier;
    private final DomainDetector domainDetector;
    private final TaskClassificationRepository repository;

    public TaskClassificationService(
        KeywordExtractor keywordExtractor,
        TaskClassifier taskClassifier,
        DomainDetector domainDetector,
        TaskClassificationRepository repository
    ) {
        this.keywordExtractor = keywordExtractor;
        this.taskClassifier = taskClassifier;
        this.domainDetector = domainDetector;
        this.repository = repository;
    }

    public TaskClassification classify(String repositoryId, String rawTask) {
        long now = System.currentTimeMillis();
        var keywords = keywordExtractor.extract(rawTask);
        var taskType = taskClassifier.classify(rawTask);
        return new TaskClassification(
            UUID.nameUUIDFromBytes(("task-classification:" + repositoryId + ":" + rawTask + ":" + now).getBytes(StandardCharsets.UTF_8)).toString(),
            repositoryId,
            rawTask == null ? "" : rawTask,
            taskType.taskType(),
            taskType.confidence(),
            domainDetector.detect(repositoryId, keywords),
            keywords,
            now
        );
    }

    public TaskClassification classifyAndSave(String repositoryId, String rawTask) {
        TaskClassification classification = classify(repositoryId, rawTask);
        repository.save(classification);
        return classification;
    }
}
