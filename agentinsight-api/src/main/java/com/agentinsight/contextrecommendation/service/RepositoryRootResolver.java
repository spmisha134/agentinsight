package com.agentinsight.contextrecommendation.service;

import com.agentinsight.source.sqlite.CodexStateRepository;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class RepositoryRootResolver {
    private final CodexStateRepository repository;

    public RepositoryRootResolver(CodexStateRepository repository) {
        this.repository = repository;
    }

    public Optional<Path> resolve(String repositoryId) {
        List<CodexStateRepository.RawThread> threads = repository.findThreads();
        if (repositoryId != null && !repositoryId.isBlank()) {
            Optional<Path> matched = threads.stream()
                .filter(thread -> matches(thread, repositoryId))
                .map(CodexStateRepository.RawThread::cwd)
                .filter(cwd -> cwd != null && !cwd.isBlank())
                .map(Path::of)
                .filter(Files::isDirectory)
                .findFirst();
            if (matched.isPresent()) {
                return matched;
            }
        }
        return threads.stream()
            .sorted(Comparator.comparingLong(CodexStateRepository.RawThread::updatedAtMs).reversed())
            .map(CodexStateRepository.RawThread::cwd)
            .filter(cwd -> cwd != null && !cwd.isBlank())
            .map(Path::of)
            .filter(Files::isDirectory)
            .findFirst()
            .or(() -> Optional.ofNullable(Path.of("").toAbsolutePath().normalize().getParent())
                .filter(path -> path != null && Files.isDirectory(path)));
    }

    private boolean matches(CodexStateRepository.RawThread thread, String repositoryId) {
        String needle = repositoryId.strip();
        return equals(thread.repositoryUrl(), needle)
            || equals(thread.cwd(), needle)
            || (thread.cwd() != null && Path.of(thread.cwd()).getFileName() != null && equals(Path.of(thread.cwd()).getFileName().toString(), needle));
    }

    private boolean equals(String value, String needle) {
        return value != null && value.equalsIgnoreCase(needle);
    }
}
