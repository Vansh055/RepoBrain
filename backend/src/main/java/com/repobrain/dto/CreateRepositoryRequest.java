package com.repobrain.dto;

import com.repobrain.entity.RepositoryVisibility;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CreateRepositoryRequest(
        @NotNull(message = "External repository ID is required")
        @Positive(message = "External repository ID must be positive")
        Long externalRepositoryId,

        @NotBlank(message = "Owner is required")
        @Size(max = 39, message = "Owner must be at most 39 characters")
        String owner,

        @NotBlank(message = "Repository name is required")
        @Size(max = 100, message = "Repository name must be at most 100 characters")
        String name,

        @Size(max = 10_000, message = "Description must be at most 10000 characters")
        String description,

        @Size(max = 255, message = "Default branch must be at most 255 characters")
        String defaultBranch,

        @NotBlank(message = "Repository URL is required")
        @Size(max = 2048, message = "Repository URL must be at most 2048 characters")
        @Pattern(regexp = "(?i)^https?://\\S+$", message = "Repository URL must use HTTP or HTTPS")
        String repositoryUrl,

        @NotNull(message = "Visibility is required")
        RepositoryVisibility visibility,

        Boolean archived) {

    public CreateRepositoryRequest {
        if (archived == null) {
            archived = false;
        }
    }
}
