package com.repobrain.analysis.model;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record RepositoryAnalysisResult(
        UUID analysisId,
        UUID repositoryId,
        Instant analyzedAt,
        String sourcePath,
        int directoryCount,
        int discoveredFileCount,
        int analyzedFileCount,
        long analyzedBytes,
        Map<RepositoryLanguage, Integer> languageFileCounts,
        List<RepositoryDirectoryInfo> directories,
        List<RepositoryFileAnalysis> files,
        List<String> warnings) {

    public RepositoryAnalysisResult {
        languageFileCounts = Map.copyOf(languageFileCounts);
        directories = List.copyOf(directories);
        files = List.copyOf(files);
        warnings = List.copyOf(warnings);
    }
}
