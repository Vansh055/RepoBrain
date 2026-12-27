package com.repobrain.pullrequest.dto;

import com.repobrain.entity.PullRequestState;

import java.time.Instant;
import java.util.UUID;

public record PullRequestResponse(
        UUID id,
        UUID repositoryId,
        long externalPullRequestId,
        int number,
        PullRequestState state,
        boolean draft,
        String title,
        String body,
        String authorLogin,
        String baseRef,
        String headRef,
        String headCommitSha,
        Instant githubCreatedAt,
        Instant githubUpdatedAt,
        Instant closedAt,
        Instant mergedAt,
        boolean filesTruncated,
        boolean commitsTruncated,
        Instant createdAt,
        Instant updatedAt) {
}
