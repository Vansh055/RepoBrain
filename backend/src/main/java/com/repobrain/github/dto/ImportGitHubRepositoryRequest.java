package com.repobrain.github.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ImportGitHubRepositoryRequest(
        @NotBlank(message = "GitHub repository URL is required")
        @Size(max = 2048, message = "GitHub repository URL must be at most 2048 characters")
        String repositoryUrl) {
}
