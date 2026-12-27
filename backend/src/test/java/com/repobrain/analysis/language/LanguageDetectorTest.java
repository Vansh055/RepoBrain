package com.repobrain.analysis.language;

import com.repobrain.analysis.model.RepositoryLanguage;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class LanguageDetectorTest {

    private final LanguageDetector detector = new LanguageDetector();

    @Test
    void detectsSupportedLanguagesCaseInsensitively() {
        assertThat(detector.detect(Path.of("src/Main.JAVA"))).isEqualTo(RepositoryLanguage.JAVA);
        assertThat(detector.detect(Path.of("src/App.tsx"))).isEqualTo(RepositoryLanguage.TYPESCRIPT);
        assertThat(detector.detect(Path.of("src/main.pyw"))).isEqualTo(RepositoryLanguage.PYTHON);
        assertThat(detector.detect(Path.of("README.MD"))).isEqualTo(RepositoryLanguage.MARKDOWN);
    }

    @Test
    void leavesUnsupportedAndExtensionlessFilesUnknown() {
        assertThat(detector.detect(Path.of("Makefile"))).isEqualTo(RepositoryLanguage.UNKNOWN);
        assertThat(detector.detect(Path.of(".editorconfig"))).isEqualTo(RepositoryLanguage.UNKNOWN);
        assertThat(detector.detect(Path.of("src/file.unknown"))).isEqualTo(RepositoryLanguage.UNKNOWN);
        assertThat(detector.detect(null)).isEqualTo(RepositoryLanguage.UNKNOWN);
    }
}
