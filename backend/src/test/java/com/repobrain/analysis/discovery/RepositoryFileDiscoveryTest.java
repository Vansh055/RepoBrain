package com.repobrain.analysis.discovery;

import com.repobrain.analysis.config.AnalysisProperties;
import com.repobrain.analysis.filter.RepositoryFileFilter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.util.unit.DataSize;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class RepositoryFileDiscoveryTest {

    @TempDir
    Path workspace;

    @TempDir
    Path outsideWorkspace;

    @Test
    void discoversNestedFilesAndDirectoriesWithoutEnteringIgnoredTrees() throws IOException {
        Files.createDirectories(workspace.resolve("repo/src/main/java"));
        Files.createDirectories(workspace.resolve("repo/.git/objects"));
        Files.createDirectories(workspace.resolve("repo/node_modules/pkg"));
        Files.writeString(workspace.resolve("repo/README.md"), "readme");
        Files.writeString(workspace.resolve("repo/src/main/java/App.java"), "class App {}");
        Files.writeString(workspace.resolve("repo/.git/objects/config"), "ignored");
        Files.writeString(workspace.resolve("repo/node_modules/pkg/index.js"), "ignored");

        FileDiscoveryResult result = discovery().discover("repo");

        assertThat(result.files()).extracting(DiscoveredSourceFile::relativePath)
                .containsExactly("README.md", "src/main/java/App.java");
        assertThat(result.directories()).extracting("path")
                .contains(".", "src", "src/main", "src/main/java")
                .doesNotContain(".git", "node_modules");
    }

    @Test
    void rejectsAbsoluteAndTraversalPaths() {
        assertThatThrownBy(() -> discovery().discover("../outside"))
                .isInstanceOf(InvalidAnalysisSourcePathException.class);
        assertThatThrownBy(() -> discovery().discover(workspace.toString()))
                .isInstanceOf(InvalidAnalysisSourcePathException.class);
        assertThatThrownBy(() -> discovery().discover("missing"))
                .isInstanceOf(AnalysisSourceNotFoundException.class);
    }

    @Test
    void rejectsSourceSymlinkThatEscapesWorkspace() throws IOException {
        try {
            Files.createSymbolicLink(workspace.resolve("linked-repo"), outsideWorkspace);
        } catch (UnsupportedOperationException | IOException exception) {
            assumeTrue(false, "Symbolic links are unavailable in this environment");
        }

        assertThatThrownBy(() -> discovery().discover("linked-repo"))
                .isInstanceOf(InvalidAnalysisSourcePathException.class);
    }

    @Test
    void stopsAtConfiguredFileLimit() throws IOException {
        Path repo = Files.createDirectory(workspace.resolve("repo"));
        for (int index = 0; index < 5; index++) {
            Files.writeString(repo.resolve("File" + index + ".java"), "class File" + index + " {}");
        }

        FileDiscoveryResult result = new RepositoryFileDiscovery(properties(3), new RepositoryFileFilter())
                .discover("repo");

        assertThat(result.files()).hasSize(3);
        assertThat(result.warnings()).contains("Maximum file count reached; remaining files were not scanned.");
    }

    private RepositoryFileDiscovery discovery() {
        return new RepositoryFileDiscovery(properties(100), new RepositoryFileFilter());
    }

    private AnalysisProperties properties(int maxFiles) {
        return new AnalysisProperties(workspace.toString(), DataSize.ofMegabytes(1), DataSize.ofMegabytes(5),
                maxFiles, 16, 8);
    }
}
