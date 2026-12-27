package com.repobrain.github.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;

public record GitHubPullRequestResponse(
        long id,
        int number,
        String state,
        boolean draft,
        String title,
        String body,
        GitHubPullRequestUserResponse user,
        GitHubPullRequestRefResponse base,
        GitHubPullRequestRefResponse head,
        @JsonProperty("created_at") Instant createdAt,
        @JsonProperty("updated_at") Instant updatedAt,
        @JsonProperty("closed_at") Instant closedAt,
        @JsonProperty("merged_at") Instant mergedAt,
        @JsonProperty("html_url") String htmlUrl) {
}
