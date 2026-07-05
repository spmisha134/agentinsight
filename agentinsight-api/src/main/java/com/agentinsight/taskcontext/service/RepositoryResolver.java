package com.agentinsight.taskcontext.service;

import com.agentinsight.source.sqlite.CodexStateRepository;
import org.springframework.stereotype.Component;

@Component
public class RepositoryResolver {
    public static final String UNKNOWN_REPOSITORY = "unknown";

    public String resolve(CodexStateRepository.RawThread thread) {
        if (thread.cwd() != null && !thread.cwd().isBlank()) {
            return thread.cwd();
        }
        if (thread.repositoryUrl() != null && !thread.repositoryUrl().isBlank()) {
            return thread.repositoryUrl();
        }
        return UNKNOWN_REPOSITORY;
    }
}
