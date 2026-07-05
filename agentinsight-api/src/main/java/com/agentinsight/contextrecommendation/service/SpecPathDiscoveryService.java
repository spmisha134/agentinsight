package com.agentinsight.contextrecommendation.service;

import com.agentinsight.contextrecommendation.model.ContextItemType;
import com.agentinsight.contextrecommendation.model.SpecPathOption;
import com.agentinsight.contextrecommendation.scanner.RepositoryContextScanner;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class SpecPathDiscoveryService {
    private final RepositoryRootResolver rootResolver;
    private final RepositoryContextScanner repositoryScanner;

    public SpecPathDiscoveryService(RepositoryRootResolver rootResolver, RepositoryContextScanner repositoryScanner) {
        this.rootResolver = rootResolver;
        this.repositoryScanner = repositoryScanner;
    }

    public List<SpecPathOption> discover(String repositoryId) {
        Path repositoryRoot = rootResolver.resolve(repositoryId).orElse(Path.of("").toAbsolutePath().normalize().getParent());
        if (repositoryRoot == null) {
            return List.of();
        }
        return repositoryScanner.scan(repositoryRoot).files().stream()
            .filter(file -> file.type() == ContextItemType.SPEC)
            .map(file -> new SpecPathOption(file.path(), label(file.path())))
            .sorted(Comparator.comparing(SpecPathOption::path))
            .toList();
    }

    private String label(String path) {
        String normalized = path.replace('\\', '/');
        int slash = normalized.lastIndexOf('/');
        return slash < 0 ? normalized : normalized.substring(slash + 1);
    }
}
