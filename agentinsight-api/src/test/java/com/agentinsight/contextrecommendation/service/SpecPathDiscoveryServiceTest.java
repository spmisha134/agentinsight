package com.agentinsight.contextrecommendation.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentinsight.config.AgentInsightProperties;
import com.agentinsight.contextrecommendation.ContextRecommendationTestFixtures;
import com.agentinsight.contextrecommendation.scanner.RepositoryContextScanner;
import com.agentinsight.source.sqlite.CodexStateRepository;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SpecPathDiscoveryServiceTest {
    @TempDir
    Path tempDir;

    @Test
    void discoversSpecDirectoriesAsSelectablePaths() throws Exception {
        Path repo = tempDir.resolve("repo");
        Files.createDirectories(repo.resolve("specs/190-context-recommendation-engine-spec"));
        Files.writeString(repo.resolve("specs/190-context-recommendation-engine-spec/requirements.md"), "# Requirements");

        SpecPathDiscoveryService service = new SpecPathDiscoveryService(
            new RepositoryRootResolver(new FakeRepository(repo)),
            new RepositoryContextScanner(ContextRecommendationTestFixtures.scannerProperties(), ContextRecommendationTestFixtures.profileLoader())
        );

        assertThat(service.discover(null))
            .anySatisfy(option -> {
                assertThat(option.path()).isEqualTo("specs/190-context-recommendation-engine-spec/requirements.md");
                assertThat(option.label()).isEqualTo("requirements.md");
            });
    }

    private static class FakeRepository extends CodexStateRepository {
        private final Path cwd;

        FakeRepository(Path cwd) {
            super(new AgentInsightProperties(cwd, cwd, cwd.resolve("agentinsight.sqlite")));
            this.cwd = cwd;
        }

        @Override
        public List<RawThread> findThreads() {
            return List.of(new RawThread("1", null, cwd.toString(), "Task", null, "main", "model", 1L, 2L, 3L));
        }
    }
}
