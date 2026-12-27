package com.repobrain.github.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record GitHubPullRequestFileResponse(
        String sha,
        String filename,
        String status,
        int additions,
        int deletions,
        int changes,
        String patch,
        @JsonProperty("previous_filename") String previousFilename) {
}
