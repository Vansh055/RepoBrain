package com.repobrain.github.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record GitHubRepositoryResponse(
        long id,
        String name,
        @JsonProperty("full_name") String fullName,
        GitHubOwnerResponse owner,
        String description,
        @JsonProperty("default_branch") String defaultBranch,
        @JsonProperty("html_url") String htmlUrl,
        @JsonProperty("private") boolean privateRepository,
        String visibility,
        boolean archived) {
}
