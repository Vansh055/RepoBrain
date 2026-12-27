package com.repobrain.analysis.service;

import java.util.UUID;

public class RepositoryAnalysisNotFoundException extends RuntimeException {
    public RepositoryAnalysisNotFoundException(UUID id) {
        super("Repository analysis result was not found: " + id);
    }
}
