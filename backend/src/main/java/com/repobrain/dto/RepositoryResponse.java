package com.repobrain.dto;

import com.repobrain.entity.Repository;
import com.repobrain.entity.RepositoryProvider;
import com.repobrain.entity.RepositoryVisibility;

import java.time.Instant;
import java.util.UUID;

public record RepositoryResponse(
        UUID id,
        RepositoryProvider provider,
        String host,
        Long externalRepositoryId,
        String owner,
        String name,
        String fullName,
        String description,
        String defaultBranch,
        String repositoryUrl,
        RepositoryVisibility visibility,
        boolean archived,
        Instant createdAt,
        Instant updatedAt) {

    public static RepositoryResponse from(Repository repository) {
        return new RepositoryResponse(
                repository.getId(),
                repository.getProvider(),
                repository.getHost(),
                repository.getExternalRepositoryId(),
                repository.getOwner(),
                repository.getName(),
                repository.getFullName(),
                repository.getDescription(),
                repository.getDefaultBranch(),
                repository.getRepositoryUrl(),
                repository.getVisibility(),
                repository.isArchived(),
                repository.getCreatedAt(),
                repository.getUpdatedAt());
    }
}
