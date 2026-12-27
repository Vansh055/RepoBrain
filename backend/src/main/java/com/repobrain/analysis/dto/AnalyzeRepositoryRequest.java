package com.repobrain.analysis.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AnalyzeRepositoryRequest(
        @NotBlank(message = "Source path is required")
        @Size(max = 1_024, message = "Source path must not exceed 1024 characters")
        String sourcePath) {
}
