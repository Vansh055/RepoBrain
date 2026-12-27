package com.repobrain.analysis.discovery;

public class InvalidAnalysisSourcePathException extends RuntimeException {
    public InvalidAnalysisSourcePathException() {
        super("Analysis source path must be a relative directory inside the configured workspace.");
    }
}
