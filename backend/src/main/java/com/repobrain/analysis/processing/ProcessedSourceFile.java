package com.repobrain.analysis.processing;

import com.repobrain.analysis.model.RepositoryLanguage;

public record ProcessedSourceFile(
        String path,
        RepositoryLanguage language,
        long sizeBytes,
        String sha256,
        String sourceText,
        String diagnostic,
        long bytesRead) {

    public boolean processed() {
        return sourceText != null;
    }
}
