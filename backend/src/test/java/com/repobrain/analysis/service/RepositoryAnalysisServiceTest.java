package com.repobrain.analysis.service;

import com.repobrain.analysis.config.AnalysisProperties;
import com.repobrain.analysis.discovery.RepositoryFileDiscovery;
import com.repobrain.analysis.filter.RepositoryFileFilter;
import com.repobrain.analysis.java.JavaSourceAnalyzer;
import com.repobrain.analysis.language.LanguageDetector;
import com.repobrain.analysis.processing.SourceFileProcessor;
import com.repobrain.service.RepositoryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.util.unit.DataSize;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RepositoryAnalysisServiceTest {

    @TempDir
    Path workspace;

    private final UUID repositoryId = UUID.randomUUID();
    private RepositoryService repositories;
    private RepositoryAnalysisService service;

    @BeforeEach
    void setUp() {
        AnalysisProperties properties = new AnalysisProperties(workspace.toString(), DataSize.ofMegabytes(1),
                DataSize.ofMegabytes(2), 100, 16, 2);
        repositories = mock(RepositoryService.class);
        when(repositories.get(repositoryId)).thenReturn(null);
        LanguageDetector languageDetector = new LanguageDetector();
        service = new RepositoryAnalysisService(repositories,
                new RepositoryFileDiscovery(properties, new RepositoryFileFilter()),
                new SourceFileProcessor(properties, languageDetector), new JavaSourceAnalyzer(), languageDetector,
                new AnalysisResultStore(properties));
    }

    @Test
    void assemblesAndCachesStructuredRepositoryAnalysis() throws IOException {
        Path source = Files.createDirectories(workspace.resolve("checkout/src"));
        Files.writeString(source.resolve("App.java"), "package demo; class App { int value; void run() {} }");
        Files.writeString(source.resolve("README.md"), "Repository notes");

        var result = service.analyze(repositoryId, "checkout");

        assertThat(result.repositoryId()).isEqualTo(repositoryId);
        assertThat(result.sourcePath()).isEqualTo("checkout");
        assertThat(result.directoryCount()).isEqualTo(2);
        assertThat(result.discoveredFileCount()).isEqualTo(2);
        assertThat(result.analyzedFileCount()).isEqualTo(2);
        assertThat(result.languageFileCounts()).containsEntry(
                com.repobrain.analysis.model.RepositoryLanguage.JAVA, 1);
        assertThat(result.files()).anySatisfy(file -> {
            assertThat(file.path()).isEqualTo("src/App.java");
            assertThat(file.javaAnalysis().parsed()).isTrue();
            assertThat(file.javaAnalysis().types()).singleElement().satisfies(type ->
                    assertThat(type.name()).isEqualTo("App"));
        });
        assertThat(service.get(result.analysisId())).isSameAs(result);
    }

    @Test
    void rejectsUnknownAnalysisIds() {
        UUID unknown = UUID.randomUUID();

        assertThatThrownBy(() -> service.get(unknown))
                .isInstanceOf(RepositoryAnalysisNotFoundException.class);
    }

    @Test
    void evictsOldResultsWhenCacheCapacityIsReached() throws IOException {
        Files.writeString(workspace.resolve("App.java"), "class App {}");
        var first = service.analyze(repositoryId, ".");
        var second = service.analyze(repositoryId, ".");
        service.analyze(repositoryId, ".");

        assertThatThrownBy(() -> service.get(first.analysisId()))
                .isInstanceOf(RepositoryAnalysisNotFoundException.class);
        assertThat(service.get(second.analysisId())).isSameAs(second);
    }
}
