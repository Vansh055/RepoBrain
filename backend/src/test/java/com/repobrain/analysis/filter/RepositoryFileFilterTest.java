package com.repobrain.analysis.filter;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class RepositoryFileFilterTest {

    private final RepositoryFileFilter filter = new RepositoryFileFilter();

    @Test
    void ignoresDependencyAndBuildDirectoriesCaseInsensitively() {
        assertThat(filter.shouldIgnoreDirectory(".git")).isTrue();
        assertThat(filter.shouldIgnoreDirectory("Node_Modules")).isTrue();
        assertThat(filter.shouldIgnoreDirectory("target")).isTrue();
        assertThat(filter.shouldIgnoreDirectory("src")).isFalse();
    }

    @Test
    void ignoresBinariesGeneratedBundlesAndLockFiles() {
        assertThat(filter.shouldIgnoreFile(Path.of("assets/logo.PNG"))).isTrue();
        assertThat(filter.shouldIgnoreFile(Path.of("web/app.min.js"))).isTrue();
        assertThat(filter.shouldIgnoreFile(Path.of("generated/Client.generated.java"))).isTrue();
        assertThat(filter.shouldIgnoreFile(Path.of("package-lock.json"))).isTrue();
        assertThat(filter.shouldIgnoreFile(Path.of("src/App.java"))).isFalse();
    }
}
