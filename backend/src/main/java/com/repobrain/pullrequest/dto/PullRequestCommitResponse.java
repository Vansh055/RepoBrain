package com.repobrain.pullrequest.dto;

import java.time.Instant;
import java.util.UUID;

public record PullRequestCommitResponse(
        UUID id,
        String commitSha,
        String authorLogin,
        String message,
        Instant committedAt,
        String htmlUrl) {
}
