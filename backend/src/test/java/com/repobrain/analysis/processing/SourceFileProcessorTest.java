package com.repobrain.analysis.processing;

import com.repobrain.analysis.config.AnalysisProperties;
import com.repobrain.analysis.discovery.DiscoveredSourceFile;
import com.repobrain.analysis.language.LanguageDetector;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.util.unit.DataSize;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SourceFileProcessorTest {

    @TempDir
    Path workspace;

    @Test
    void processesUtf8SourceAndReturnsHashWithoutErrors() throws IOException {
        Path file = Files.writeString(workspace.resolve("Example.java"), "class Example { }\n");
        ProcessedSourceFile result = processor(1_024, 2_048)
                .process(List.of(discovered(file))).files().getFirst();

        assertThat(result.processed()).isTrue();
        assertThat(result.sourceText()).isEqualTo("class Example { }\n");
        assertThat(result.sha256()).hasSize(64);
        assertThat(result.diagnostic()).isNull();
    }

    @Test
    void skipsOversizedBinaryMalformedAndUnsupportedFilesGracefully() throws IOException {
        Path large = Files.writeString(workspace.resolve("Large.java"), "0123456789");
        Path binary = workspace.resolve("Binary.java");
        Files.write(binary, new byte[]{'c', 'l', 'a', 's', 's', 0, 'X'});
        Path malformed = workspace.resolve("Malformed.py");
        Files.write(malformed, new byte[]{(byte) 0xc3, 0x28});
        Path unknown = Files.writeString(workspace.resolve("unknown.dat.txt"), "content");

        SourceProcessingResult result = processor(8, 1_024).process(List.of(
                discovered(large), discovered(binary), discovered(malformed), discovered(unknown)));

        assertThat(result.files()).allMatch(file -> !file.processed());
        assertThat(result.files()).extracting(ProcessedSourceFile::diagnostic)
                .contains("File exceeds the per-file size limit.", "Binary content was skipped.",
                        "Source file is not valid UTF-8 text.");
    }

    @Test
    void observesCumulativeByteBudget() throws IOException {
        Path first = Files.writeString(workspace.resolve("First.java"), "class First {}\n");
        Path second = Files.writeString(workspace.resolve("Second.java"), "class Second {}\n");

        SourceProcessingResult result = processor(1_024, 16).process(List.of(discovered(first), discovered(second)));

        assertThat(result.totalBytesRead()).isLessThanOrEqualTo(16);
        assertThat(result.warnings()).contains("Total source-size limit reached; remaining eligible files were skipped.");
    }

    private SourceFileProcessor processor(long maxFileBytes, long maxTotalBytes) {
        return new SourceFileProcessor(new AnalysisProperties(workspace.toString(), DataSize.ofBytes(maxFileBytes),
                DataSize.ofBytes(maxTotalBytes), 100, 16, 8), new LanguageDetector());
    }

    private DiscoveredSourceFile discovered(Path path) throws IOException {
        return new DiscoveredSourceFile(path.getFileName().toString(), path, workspace, Files.size(path));
    }
}
