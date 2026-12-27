package com.repobrain.analysis.processing;

import java.util.List;

public record SourceProcessingResult(
        List<ProcessedSourceFile> files,
        long totalBytesRead,
        List<String> warnings) {

    public SourceProcessingResult {
        files = List.copyOf(files);
        warnings = List.copyOf(warnings);
    }
}
