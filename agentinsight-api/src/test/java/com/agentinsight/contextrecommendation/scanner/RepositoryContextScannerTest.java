package com.agentinsight.contextrecommendation.scanner;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentinsight.contextrecommendation.ContextRecommendationTestFixtures;
import com.agentinsight.contextrecommendation.model.ContextItemType;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RepositoryContextScannerTest {
    @TempDir
    Path tempDir;

    @Test
    void classifiesRepositoryFilesFromConfiguredTechnologyPatterns() throws Exception {
        Files.createDirectories(tempDir.resolve("src/main/kotlin/com/acme"));
        Files.createDirectories(tempDir.resolve("src/test/kotlin/com/acme"));
        Files.createDirectories(tempDir.resolve("frontend/src/components"));
        Files.createDirectories(tempDir.resolve("node_modules/react"));
        Files.writeString(tempDir.resolve("src/main/kotlin/com/acme/Application.kt"), "class Application");
        Files.writeString(tempDir.resolve("src/test/kotlin/com/acme/ApplicationTest.kt"), "class ApplicationTest");
        Files.writeString(tempDir.resolve("frontend/src/components/App.tsx"), "export function App() { return null; }");
        Files.writeString(tempDir.resolve("package.json"), "{}");

        RepositoryContextScanner scanner = new RepositoryContextScanner(
            ContextRecommendationTestFixtures.scannerProperties(),
            ContextRecommendationTestFixtures.profileLoader()
        );

        RepositoryScanResult result = scanner.scan(tempDir);

        assertThat(result.files())
            .anySatisfy(file -> {
                assertThat(file.path()).endsWith("Application.kt");
                assertThat(file.type()).isEqualTo(ContextItemType.BACKEND_SOURCE);
            })
            .anySatisfy(file -> {
                assertThat(file.path()).endsWith("ApplicationTest.kt");
                assertThat(file.type()).isEqualTo(ContextItemType.TEST);
            })
            .anySatisfy(file -> {
                assertThat(file.path()).endsWith("App.tsx");
                assertThat(file.type()).isEqualTo(ContextItemType.FRONTEND_SOURCE);
            })
            .anySatisfy(file -> {
                assertThat(file.path()).isEqualTo("package.json");
                assertThat(file.type()).isEqualTo(ContextItemType.CONFIG);
            });
        assertThat(result.ignoredCandidates()).anySatisfy(file -> assertThat(file.path()).contains("node_modules"));
    }

    @Test
    void architectureCandidatePatternsComeFromConfiguration() {
        RepositoryContextScanner scanner = new RepositoryContextScanner(
            ContextRecommendationTestFixtures.scannerProperties(),
            ContextRecommendationTestFixtures.profileLoader()
        );

        assertThat(scanner.matchesArchitectureCandidate("src/main/kotlin/com/acme/service/CustomerService.kt")).isTrue();
        assertThat(scanner.matchesArchitectureCandidate("random/image.png")).isFalse();
    }
}
