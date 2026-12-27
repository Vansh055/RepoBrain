package com.repobrain.github.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record GitHubPullRequestCommitResponse(
        String sha,
        GitHubPullRequestUserResponse author,
        GitHubCommitMetadataResponse commit,
        @JsonProperty("html_url") String htmlUrl) {
}
