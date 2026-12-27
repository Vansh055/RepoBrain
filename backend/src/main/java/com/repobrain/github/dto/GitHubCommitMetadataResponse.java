package com.repobrain.github.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;

public record GitHubCommitMetadataResponse(
        String message,
        GitHubCommitPersonResponse author) {

    public record GitHubCommitPersonResponse(String name, String email, Instant date) {
    }
}
