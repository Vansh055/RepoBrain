package com.repobrain.github.service;

import com.repobrain.entity.RepositoryVisibility;
import com.repobrain.github.dto.GitHubOwnerResponse;
import com.repobrain.github.dto.GitHubRepositoryResponse;
import com.repobrain.github.exception.GitHubApiException;
import com.repobrain.github.exception.GitHubPrivateRepositoryUnsupportedException;
import com.repobrain.github.url.GitHubRepositoryUrlParser;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GitHubRepositoryMapperTest {

    private final GitHubRepositoryMapper mapper = new GitHubRepositoryMapper(new GitHubRepositoryUrlParser());

    @Test
    void mapsPublicGitHubMetadataToCreateAndUpdateRequests() {
        GitHubRepositoryResponse remote = publicRepository();

        var create = mapper.toCreateRequest(remote);
        var update = mapper.toUpdateRequest(remote);

        assertThat(create.externalRepositoryId()).isEqualTo(987L);
        assertThat(create.owner()).isEqualTo("acme");
        assertThat(create.name()).isEqualTo("widget");
        assertThat(create.repositoryUrl()).isEqualTo("https://github.com/acme/widget");
        assertThat(create.visibility()).isEqualTo(RepositoryVisibility.PUBLIC);
        assertThat(create.archived()).isTrue();
        assertThat(update.description()).isEqualTo("Example");
        assertThat(update.defaultBranch()).isEqualTo("main");
    }

    @Test
    void refusesPrivateRepositoriesEvenWhenAnApiTokenCanReadThem() {
        GitHubRepositoryResponse privateRepository = new GitHubRepositoryResponse(
                987, "widget", "acme/widget", new GitHubOwnerResponse("acme"), null,
                "main", "https://github.com/acme/widget", true, "private", false);

        assertThatThrownBy(() -> mapper.toCreateRequest(privateRepository))
                .isInstanceOf(GitHubPrivateRepositoryUnsupportedException.class);
    }

    @Test
    void rejectsIncompleteMetadataFromGitHubAsAnUpstreamFailure() {
        assertThatThrownBy(() -> mapper.toCreateRequest(null))
                .isInstanceOf(GitHubApiException.class)
                .hasMessage("GitHub returned invalid repository metadata.");
    }

    private GitHubRepositoryResponse publicRepository() {
        return new GitHubRepositoryResponse(987, "widget", "acme/widget", new GitHubOwnerResponse("acme"),
                "Example", "main", "https://github.com/acme/widget", false, "public", true);
    }
}
