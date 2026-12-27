package com.repobrain.analysis.model;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RepositoryAnalysisModelTest {

    @Test
    void resultModelsDefensivelyCopyCollections() {
        List<String> warnings = new ArrayList<>(List.of("skipped"));
        EnumMap<RepositoryLanguage, Integer> counts = new EnumMap<>(RepositoryLanguage.class);
        counts.put(RepositoryLanguage.JAVA, 1);

        RepositoryAnalysisResult result = new RepositoryAnalysisResult(
                UUID.randomUUID(), UUID.randomUUID(), Instant.now(), "samples/repo", 1, 1, 1, 12,
                counts, List.of(new RepositoryDirectoryInfo(".", 1, 0)), List.of(), warnings);
        warnings.add("later");
        counts.put(RepositoryLanguage.PYTHON, 1);

        assertThat(result.warnings()).containsExactly("skipped");
        assertThat(result.languageFileCounts()).containsOnlyKeys(RepositoryLanguage.JAVA);
        assertThatThrownBy(() -> result.warnings().add("mutation"))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void javaFileModelsCopyNestedCollections() {
        List<String> modifiers = new ArrayList<>(List.of("public"));
        JavaTypeInfo type = new JavaTypeInfo("Example", JavaTypeKind.CLASS, modifiers,
                null, List.of(), List.of(), List.of());
        JavaFileAnalysis javaFile = new JavaFileAnalysis("sample", List.of(), List.of(type), true, null);
        modifiers.add("static");

        assertThat(javaFile.types().getFirst().modifiers()).containsExactly("public");
    }
}
