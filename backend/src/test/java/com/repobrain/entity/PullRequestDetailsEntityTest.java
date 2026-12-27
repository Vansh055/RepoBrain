package com.repobrain.entity;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class PullRequestDetailsEntityTest {

    @Test
    void storesChangedFileCountsAndSignalsTruncatedPatch() {
        PullRequest pullRequest = pullRequest();
        PullRequestChangedFile file = PullRequestChangedFile.create(pullRequest, "src/App.java", "src/Old.java",
                "renamed", 10, 2, 12, "blob-sha", null, true);

        assertThat(file.getPullRequest()).isSameAs(pullRequest);
        assertThat(file.getFilename()).isEqualTo("src/App.java");
        assertThat(file.getPreviousFilename()).isEqualTo("src/Old.java");
        assertThat(file.getAdditions()).isEqualTo(10);
        assertThat(file.getDeletions()).isEqualTo(2);
        assertThat(file.isPatchTruncated()).isTrue();
    }

    @Test
    void storesCommitIdentityAndMetadataWithoutUsingItAsInternalId() {
        PullRequestCommit commit = PullRequestCommit.create(pullRequest(), "0123456789abcdef", "dev-user",
                "Update App", Instant.parse("2025-01-02T03:04:05Z"),
                "https://github.com/acme/widget/commit/0123456789abcdef");

        assertThat(commit.getId()).isNull();
        assertThat(commit.getCommitSha()).isEqualTo("0123456789abcdef");
        assertThat(commit.getAuthorLogin()).isEqualTo("dev-user");
        assertThat(commit.getMessage()).isEqualTo("Update App");
    }

    private PullRequest pullRequest() {
        Repository repository = Repository.create(1L, "acme", "widget", null, "main",
                "https://github.com/acme/widget", RepositoryVisibility.PUBLIC, false);
        Instant now = Instant.now();
        return PullRequest.create(repository, 2L, 3, PullRequestState.OPEN, false, "Title", null,
                "dev-user", "main", "topic", "abc", now, now, null, null);
    }
}
