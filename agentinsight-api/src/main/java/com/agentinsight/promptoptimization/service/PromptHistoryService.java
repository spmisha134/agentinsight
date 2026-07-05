package com.agentinsight.promptoptimization.service;

import com.agentinsight.promptoptimization.model.PromptHistoryItem;
import com.agentinsight.promptoptimization.model.PromptOptimizationRequest;
import com.agentinsight.promptoptimization.model.PromptOptimizationResponse;
import com.agentinsight.promptoptimization.repository.PromptHistoryRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class PromptHistoryService {
    private final PromptHistoryRepository repository;

    public PromptHistoryService(PromptHistoryRepository repository) {
        this.repository = repository;
    }

    public void save(PromptOptimizationRequest request, PromptOptimizationResponse response) {
        repository.save(request, response);
    }

    public List<PromptHistoryItem> list() {
        return repository.findAll();
    }

    public Optional<PromptHistoryItem> get(String id) {
        return repository.findById(id);
    }

    public void delete(String id) {
        repository.delete(id);
    }
}

