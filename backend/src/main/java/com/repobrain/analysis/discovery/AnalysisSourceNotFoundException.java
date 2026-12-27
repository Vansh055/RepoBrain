package com.repobrain.analysis.discovery;

public class AnalysisSourceNotFoundException extends RuntimeException {
    public AnalysisSourceNotFoundException() {
        super("Analysis source directory was not found inside the configured workspace.");
    }
}
