package com.repobrain.pullrequest.service;

import com.repobrain.entity.PullRequest;
import com.repobrain.entity.PullRequestChangedFile;
import com.repobrain.entity.PullRequestCommit;
import com.repobrain.entity.PullRequestState;
import com.repobrain.entity.Repository;
import com.repobrain.entity.RepositoryVisibility;
import com.repobrain.github.client.GitHubPullRequestClient;
import com.repobrain.github.dto.GitHubCommitMetadataResponse;
import com.repobrain.github.dto.GitHubPullRequestCommitResponse;
import com.repobrain.github.dto.GitHubPullRequestFileResponse;
import com.repobrain.github.dto.GitHubPullRequestRefResponse;
import com.repobrain.github.dto.GitHubPullRequestResponse;
import com.repobrain.github.dto.GitHubPullRequestUserResponse;
import com.repobrain.github.service.GitHubPullRequestMapper;
import com.repobrain.pullrequest.dto.RepositoryPullRequestSyncResponse;
import com.repobrain.repository.PullRequestChangedFileJpaRepository;
import com.repobrain.repository.PullRequestCommitJpaRepository;
import com.repobrain.repository.PullRequestJpaRepository;
import com.repobrain.repository.RepositoryJpaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PullRequestServiceTest {

    private final UUID repositoryId = UUID.randomUUID();
    private final UUID pullRequestId = UUID.randomUUID();
    private Repository repository;
    private PullRequestJpaRepository pullRequests;
    private PullRequestChangedFileJpaRepository changedFiles;
    private PullRequestCommitJpaRepository commits;
    private GitHubPullRequestClient gitHub;
    private PullRequestService service;

    @BeforeEach
    void setUp() {
        repository = Repository.create(81L, "acme", "widget", null, "main",
                "https://github.com/acme/widget", RepositoryVisibility.PUBLIC, false);
        ReflectionTestUtils.setField(repository, "id", repositoryId);
        RepositoryJpaRepository repositories = mock(RepositoryJpaRepository.class);
        pullRequests = mock(PullRequestJpaRepository.class);
        changedFiles = mock(PullRequestChangedFileJpaRepository.class);
        commits = mock(PullRequestCommitJpaRepository.class);
        gitHub = mock(GitHubPullRequestClient.class);
        when(repositories.findById(repositoryId)).thenReturn(Optional.of(repository));
        service = new PullRequestService(repositories, pullRequests, changedFiles, commits, gitHub,
                new GitHubPullRequestMapper(), new PullRequestDtoMapper());
    }

    @Test
    void repositorySyncUpsertsMetadataAndHonorsTheRequestCap() {
        when(gitHub.listPullRequests("acme", "widget", 1, 100))
                .thenReturn(java.util.Collections.nCopies(100, response(9001, 42, "open", null)));
        when(gitHub.listPullRequests("acme", "widget", 2, 100))
                .thenReturn(java.util.Collections.nCopies(100, response(9101, 142, "open", null)));
        when(gitHub.listPullRequests("acme", "widget", 3, 100))
                .thenReturn(java.util.Collections.nCopies(100, response(9201, 242, "open", null)));
        when(gitHub.listPullRequests("acme", "widget", 4, 100))
                .thenReturn(java.util.Collections.nCopies(100, response(9301, 342, "open", null)));
        when(gitHub.listPullRequests("acme", "widget", 5, 100))
                .thenReturn(java.util.Collections.nCopies(100, response(9401, 442, "open", null)));
        when(pullRequests.findByRepository_IdAndExternalPullRequestId(eq(repositoryId), any(Long.class)))
                .thenReturn(Optional.empty());
        when(pullRequests.findByRepository_IdAndNumber(eq(repositoryId), anyInt())).thenReturn(Optional.empty());
        when(pullRequests.save(any(PullRequest.class))).thenAnswer(invocation -> invocation.getArgument(0));

        RepositoryPullRequestSyncResponse result = service.synchronizeRepository(repositoryId);

        assertThat(result.syncedCount()).isEqualTo(500);
        assertThat(result.limitReached()).isTrue();
        verify(gitHub).listPullRequests("acme", "widget", 5, 100);
    }

    @Test
    void individualSyncRefreshesMetadataAndSafelyStoresFilesAndCommits() {
        PullRequest pullRequest = new GitHubPullRequestMapper().create(repository, response(9001, 42, "open", null));
        ReflectionTestUtils.setField(pullRequest, "id", pullRequestId);
        when(pullRequests.findById(pullRequestId)).thenReturn(Optional.of(pullRequest));
        when(pullRequests.save(any(PullRequest.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(gitHub.getPullRequest("acme", "widget", 42)).thenReturn(response(9001, 42, "closed", null));
        when(gitHub.listChangedFiles("acme", "widget", 42, 1, 100)).thenReturn(List.of(
                new GitHubPullRequestFileResponse("blob", "src/App.java", "modified", 2, 1, 3,
                        "x".repeat(100_001), null)));
        when(gitHub.listCommits("acme", "widget", 42, 1, 100)).thenReturn(List.of(
                new GitHubPullRequestCommitResponse("commit-sha", new GitHubPullRequestUserResponse("dev"),
                        new GitHubCommitMetadataResponse("Update app", null),
                        "https://github.com/acme/widget/commit/commit-sha")));
        when(changedFiles.findAllByPullRequest_IdOrderByFilenameAsc(pullRequestId)).thenReturn(List.of(
                PullRequestChangedFile.create(pullRequest, "src/App.java", null, "modified", 2, 1, 3,
                        "blob", null, true)));
        when(commits.findAllByPullRequest_IdOrderByCommittedAtAsc(pullRequestId)).thenReturn(List.of(
                PullRequestCommit.create(pullRequest, "commit-sha", "dev", "Update app", null,
                        "https://github.com/acme/widget/commit/commit-sha")));

        var result = service.synchronize(pullRequestId);

        assertThat(result.pullRequest().state()).isEqualTo(PullRequestState.CLOSED);
        assertThat(result.pullRequest().filesTruncated()).isTrue();
        assertThat(result.changedFiles()).singleElement().satisfies(file -> {
            assertThat(file.patch()).isNull();
            assertThat(file.patchTruncated()).isTrue();
        });
        assertThat(result.commits()).singleElement().satisfies(commit ->
                assertThat(commit.commitSha()).isEqualTo("commit-sha"));
        verify(changedFiles).deleteAllByPullRequest_Id(pullRequestId);
        verify(commits).deleteAllByPullRequest_Id(pullRequestId);
    }

    @Test
    void refusesToFetchPrivateRepositoryPullRequests() {
        Repository privateRepository = Repository.create(82L, "acme", "private", null, "main",
                "https://github.com/acme/private", RepositoryVisibility.PRIVATE, false);
        ReflectionTestUtils.setField(privateRepository, "id", repositoryId);
        com.repobrain.repository.RepositoryJpaRepository repositories = mock(
                com.repobrain.repository.RepositoryJpaRepository.class);
        when(repositories.findById(repositoryId)).thenReturn(Optional.of(privateRepository));
        PullRequestService privateService = new PullRequestService(repositories, pullRequests, changedFiles,
                commits, gitHub, new GitHubPullRequestMapper(), new PullRequestDtoMapper());

        assertThatThrownBy(() -> privateService.synchronizeRepository(repositoryId))
                .isInstanceOf(com.repobrain.github.exception.GitHubPrivateRepositoryUnsupportedException.class);
    }

    @Test
    void fetchesChangedFilesAndCommitsAcrossPages() {
        PullRequest pullRequest = new GitHubPullRequestMapper().create(repository, response(9001, 42, "open", null));
        ReflectionTestUtils.setField(pullRequest, "id", pullRequestId);
        when(pullRequests.findById(pullRequestId)).thenReturn(Optional.of(pullRequest));
        when(pullRequests.save(any(PullRequest.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(gitHub.getPullRequest("acme", "widget", 42)).thenReturn(response(9001, 42, "open", null));
        List<GitHubPullRequestFileResponse> firstFilePage = java.util.stream.IntStream.range(0, 100)
                .mapToObj(index -> new GitHubPullRequestFileResponse("blob" + index,
                        "src/File" + index + ".java", "modified", 1, 0, 1, null, null))
                .toList();
        when(gitHub.listChangedFiles("acme", "widget", 42, 1, 100)).thenReturn(firstFilePage);
        when(gitHub.listChangedFiles("acme", "widget", 42, 2, 100)).thenReturn(List.of(
                new GitHubPullRequestFileResponse("blob-last", "src/Last.java", "added", 2, 0, 2, null, null)));
        List<GitHubPullRequestCommitResponse> firstCommitPage = java.util.stream.IntStream.range(0, 100)
                .mapToObj(index -> new GitHubPullRequestCommitResponse("commit" + index,
                        new GitHubPullRequestUserResponse("dev"),
                        new GitHubCommitMetadataResponse("Commit " + index, null), null))
                .toList();
        when(gitHub.listCommits("acme", "widget", 42, 1, 100)).thenReturn(firstCommitPage);
        when(gitHub.listCommits("acme", "widget", 42, 2, 100)).thenReturn(List.of(
                new GitHubPullRequestCommitResponse("commit-last", new GitHubPullRequestUserResponse("dev"),
                        new GitHubCommitMetadataResponse("Last commit", null), null)));

        service.synchronize(pullRequestId);

        verify(gitHub).listChangedFiles("acme", "widget", 42, 2, 100);
        verify(gitHub).listCommits("acme", "widget", 42, 2, 100);
    }

    private GitHubPullRequestResponse response(long id, int number, String state, Instant mergedAt) {
        Instant now = Instant.parse("2025-01-02T03:04:05Z");
        return new GitHubPullRequestResponse(id, number, state, false, "Title", "Body",
                new GitHubPullRequestUserResponse("dev"),
                new GitHubPullRequestRefResponse("main", "base"),
                new GitHubPullRequestRefResponse("topic", "head"), now, now,
                "closed".equals(state) ? now : null, mergedAt, "https://github.com/acme/widget/pull/" + number);
    }
}
