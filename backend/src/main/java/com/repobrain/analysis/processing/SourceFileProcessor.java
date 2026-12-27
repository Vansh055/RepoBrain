package com.repobrain.analysis.processing;

import com.repobrain.analysis.config.AnalysisProperties;
import com.repobrain.analysis.discovery.DiscoveredSourceFile;
import com.repobrain.analysis.language.LanguageDetector;
import com.repobrain.analysis.model.RepositoryLanguage;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

@Service
public class SourceFileProcessor {

    private static final long MAX_SINGLE_READ_BYTES = 10L * 1024 * 1024;

    private final AnalysisProperties properties;
    private final LanguageDetector languageDetector;

    public SourceFileProcessor(AnalysisProperties properties, LanguageDetector languageDetector) {
        this.properties = properties;
        this.languageDetector = languageDetector;
    }

    public SourceProcessingResult process(List<DiscoveredSourceFile> discoveredFiles) {
        List<ProcessedSourceFile> results = new ArrayList<>(discoveredFiles.size());
        List<String> warnings = new ArrayList<>();
        long totalBytesRead = 0;
        long maxTotalBytes = properties.maxTotalSize().toBytes();
        long maxFileBytes = Math.min(properties.maxFileSize().toBytes(), MAX_SINGLE_READ_BYTES);

        for (DiscoveredSourceFile file : discoveredFiles) {
            RepositoryLanguage language = languageDetector.detect(file.sourcePath());
            if (language == RepositoryLanguage.UNKNOWN) {
                results.add(skipped(file, language, "Unsupported file type."));
                continue;
            }
            if (file.sizeBytes() > maxFileBytes) {
                results.add(skipped(file, language, "File exceeds the per-file size limit."));
                continue;
            }
            if (file.sizeBytes() > maxTotalBytes - totalBytesRead) {
                results.add(skipped(file, language, "Total source-size limit reached."));
                warnings.add("Total source-size limit reached; remaining eligible files were skipped.");
                continue;
            }

            ProcessedSourceFile processed = processOne(file, language, maxFileBytes, maxTotalBytes - totalBytesRead);
            results.add(processed);
            totalBytesRead += processed.bytesRead();
        }
        return new SourceProcessingResult(results, totalBytesRead, warnings.stream().distinct().toList());
    }

    private ProcessedSourceFile processOne(
            DiscoveredSourceFile file, RepositoryLanguage language, long maxFileBytes, long remainingBytes) {
        try {
            java.nio.file.Path realFile = file.sourcePath().toRealPath();
            if (!realFile.startsWith(file.sourceRoot())) {
                return skipped(file, language, "File path escaped the selected source directory.");
            }
            BasicFileAttributes attributes = Files.readAttributes(
                    realFile, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
            if (!attributes.isRegularFile()) {
                return skipped(file, language, "File changed or became a symbolic link during analysis.");
            }
            if (attributes.size() > maxFileBytes) {
                return skipped(file, language, "File exceeds the per-file size limit.");
            }
            if (attributes.size() > remainingBytes) {
                return skipped(file, language, "Total source-size limit reached.");
            }

            int readLimit = (int) Math.min(Math.min(maxFileBytes, remainingBytes), Integer.MAX_VALUE);
            byte[] bytes;
            try (InputStream input = Files.newInputStream(
                    realFile, StandardOpenOption.READ, LinkOption.NOFOLLOW_LINKS)) {
                bytes = input.readNBytes(readLimit);
            }
            if (Files.size(realFile) > bytes.length) {
                return skipped(file, language, "File changed while being read.", bytes.length);
            }
            if (containsNullByte(bytes)) {
                return skipped(file, language, "Binary content was skipped.", bytes.length);
            }

            String sourceText;
            try {
                sourceText = StandardCharsets.UTF_8.newDecoder()
                        .onMalformedInput(CodingErrorAction.REPORT)
                        .onUnmappableCharacter(CodingErrorAction.REPORT)
                        .decode(ByteBuffer.wrap(bytes))
                        .toString();
            } catch (CharacterCodingException exception) {
                return skipped(file, language, "Source file is not valid UTF-8 text.", bytes.length);
            }
            return new ProcessedSourceFile(file.relativePath(), language, bytes.length,
                    sha256(bytes), sourceText, null, bytes.length);
        } catch (IOException exception) {
            return skipped(file, language, "File could not be read safely.");
        }
    }

    private ProcessedSourceFile skipped(DiscoveredSourceFile file, RepositoryLanguage language, String diagnostic) {
        return new ProcessedSourceFile(file.relativePath(), language, file.sizeBytes(), null, null, diagnostic, 0);
    }

    private ProcessedSourceFile skipped(
            DiscoveredSourceFile file, RepositoryLanguage language, String diagnostic, long bytesRead) {
        return new ProcessedSourceFile(file.relativePath(), language, file.sizeBytes(), null, null, diagnostic, bytesRead);
    }

    private boolean containsNullByte(byte[] bytes) {
        for (byte value : bytes) {
            if (value == 0) {
                return true;
            }
        }
        return false;
    }

    private String sha256(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }
}
