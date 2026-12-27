package com.repobrain.analysis.model;

public record RepositoryFileAnalysis(
        String path,
        RepositoryLanguage language,
        long sizeBytes,
        String sha256,
        boolean processed,
        String diagnostic,
        JavaFileAnalysis javaAnalysis) {
}
