package com.repobrain.github.service;

import com.repobrain.entity.PullRequest;
import com.repobrain.entity.PullRequestState;
import com.repobrain.entity.Repository;
import com.repobrain.entity.RepositoryVisibility;
import com.repobrain.github.dto.GitHubPullRequestRefResponse;
import com.repobrain.github.dto.GitHubPullRequestResponse;
import com.repobrain.github.dto.GitHubPullRequestUserResponse;
import com.repobrain.github.exception.GitHubApiException;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GitHubPullRequestMapperTest {

    private final GitHubPullRequestMapper mapper = new GitHubPullRequestMapper();
    private final Repository repository = Repository.create(81L, "acme", "widget", null, "main",
            "https://github.com/acme/widget", RepositoryVisibility.PUBLIC, false);

    @Test
    void mapsOpenAndMergedStatesAndKeepsGitHubIdsExternal() {
        PullRequest open = mapper.create(repository, response("open", null));
        PullRequest merged = mapper.create(repository, response("closed", Instant.parse("2025-01-03T00:00:00Z")));

        assertThat(open.getExternalPullRequestId()).isEqualTo(9001L);
        assertThat(open.getNumber()).isEqualTo(42);
        assertThat(open.getState()).isEqualTo(PullRequestState.OPEN);
        assertThat(merged.getState()).isEqualTo(PullRequestState.MERGED);
    }

    @Test
    void rejectsInvalidOrMismatchedGitHubDataSafely() {
        GitHubPullRequestResponse unsupported = new GitHubPullRequestResponse(9001, 42, "unknown", false,
                "title", null, new GitHubPullRequestUserResponse("dev"),
                new GitHubPullRequestRefResponse("main", "a"),
                new GitHubPullRequestRefResponse("topic", "b"), Instant.now(), Instant.now(), null, null, null);

        assertThatThrownBy(() -> mapper.create(repository, unsupported))
                .isInstanceOf(GitHubApiException.class);
        PullRequest entity = mapper.create(repository, response("open", null));
        GitHubPullRequestResponse wrongIdentity = new GitHubPullRequestResponse(9002, 42, "open", false,
                "title", null, new GitHubPullRequestUserResponse("dev"),
                new GitHubPullRequestRefResponse("main", "a"),
                new GitHubPullRequestRefResponse("topic", "b"), Instant.now(), Instant.now(), null, null, null);
        assertThatThrownBy(() -> mapper.update(entity, wrongIdentity))
                .isInstanceOf(GitHubApiException.class);
    }

    private GitHubPullRequestResponse response(String state, Instant mergedAt) {
        Instant created = Instant.parse("2025-01-02T03:04:05Z");
        return new GitHubPullRequestResponse(9001, 42, state, false, "Add widget", "Body",
                new GitHubPullRequestUserResponse("dev-user"),
                new GitHubPullRequestRefResponse("main", "base-sha"),
                new GitHubPullRequestRefResponse("feature", "head-sha"), created, created, mergedAt, mergedAt,
                "https://github.com/acme/widget/pull/42");
    }
}
