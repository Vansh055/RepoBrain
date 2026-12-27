package com.repobrain.entity;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class PullRequestEntityTest {

    @Test
    void keepsInternalAndGitHubIdentitySeparateAndUpdatesMetadata() {
        Instant created = Instant.parse("2025-01-02T03:04:05Z");
        Instant updated = created.plusSeconds(3600);
        Repository repository = Repository.create(812L, "acme", "widget", null, "main",
                "https://github.com/acme/widget", RepositoryVisibility.PUBLIC, false);

        PullRequest pullRequest = PullRequest.create(repository, 90_001L, 42, PullRequestState.OPEN,
                true, "Add a widget", "Description", "dev-user", "main", "feature/widget", "abc123",
                created, updated, null, null);

        assertThat(pullRequest.getId()).isNull();
        assertThat(pullRequest.getRepository()).isSameAs(repository);
        assertThat(pullRequest.getExternalPullRequestId()).isEqualTo(90_001L);
        assertThat(pullRequest.getNumber()).isEqualTo(42);
        assertThat(pullRequest.getState()).isEqualTo(PullRequestState.OPEN);
        assertThat(pullRequest.isDraft()).isTrue();

        pullRequest.updateMetadata(PullRequestState.MERGED, false, "Add a widget", "Description", "dev-user",
                "main", "feature/widget", "def456", created, updated, updated, updated);

        assertThat(pullRequest.getState()).isEqualTo(PullRequestState.MERGED);
        assertThat(pullRequest.isDraft()).isFalse();
        assertThat(pullRequest.getHeadCommitSha()).isEqualTo("def456");
        assertThat(pullRequest.getMergedAt()).isEqualTo(updated);
    }
}
