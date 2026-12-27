package com.repobrain.pullrequest.service;

import com.repobrain.entity.PullRequest;
import com.repobrain.entity.PullRequestChangedFile;
import com.repobrain.entity.PullRequestCommit;
import com.repobrain.entity.PullRequestState;
import com.repobrain.entity.Repository;
import com.repobrain.entity.RepositoryVisibility;
import com.repobrain.exception.DuplicatePullRequestException;
import com.repobrain.exception.PullRequestNotFoundException;
import com.repobrain.exception.RepositoryNotFoundException;
import com.repobrain.github.client.GitHubPullRequestClient;
import com.repobrain.github.dto.GitHubPullRequestCommitResponse;
import com.repobrain.github.dto.GitHubPullRequestFileResponse;
import com.repobrain.github.dto.GitHubPullRequestResponse;
import com.repobrain.github.exception.GitHubApiException;
import com.repobrain.github.exception.GitHubPrivateRepositoryUnsupportedException;
import com.repobrain.github.service.GitHubPullRequestMapper;
import com.repobrain.pullrequest.dto.PullRequestDetailResponse;
import com.repobrain.pullrequest.dto.PullRequestResponse;
import com.repobrain.pullrequest.dto.RepositoryPullRequestSyncResponse;
import com.repobrain.repository.PullRequestChangedFileJpaRepository;
import com.repobrain.repository.PullRequestCommitJpaRepository;
import com.repobrain.repository.PullRequestJpaRepository;
import com.repobrain.repository.RepositoryJpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Service
public class PullRequestService {

    private static final int PAGE_SIZE = 100;
    private static final int MAX_PAGE_SIZE = 100;
    private static final int MAX_REPOSITORY_SYNC_PULL_REQUESTS = 500;
    private static final int MAX_CHANGED_FILES = 3_000;
    private static final int MAX_COMMITS = 250;
    private static final int MAX_PATCH_CHARS_PER_FILE = 100_000;
    private static final int MAX_TOTAL_PATCH_CHARS = 2_000_000;
    private static final String PATCH_UNAVAILABLE = null;

    private final RepositoryJpaRepository repositoryJpaRepository;
    private final PullRequestJpaRepository pullRequestJpaRepository;
    private final PullRequestChangedFileJpaRepository changedFileJpaRepository;
    private final PullRequestCommitJpaRepository commitJpaRepository;
    private final GitHubPullRequestClient gitHubClient;
    private final GitHubPullRequestMapper gitHubMapper;
    private final PullRequestDtoMapper dtoMapper;

    public PullRequestService(
            RepositoryJpaRepository repositoryJpaRepository,
            PullRequestJpaRepository pullRequestJpaRepository,
            PullRequestChangedFileJpaRepository changedFileJpaRepository,
            PullRequestCommitJpaRepository commitJpaRepository,
            GitHubPullRequestClient gitHubClient,
            GitHubPullRequestMapper gitHubMapper,
            PullRequestDtoMapper dtoMapper) {
        this.repositoryJpaRepository = repositoryJpaRepository;
        this.pullRequestJpaRepository = pullRequestJpaRepository;
        this.changedFileJpaRepository = changedFileJpaRepository;
        this.commitJpaRepository = commitJpaRepository;
        this.gitHubClient = gitHubClient;
        this.gitHubMapper = gitHubMapper;
        this.dtoMapper = dtoMapper;
    }

    @Transactional(readOnly = true)
    public Page<PullRequestResponse> list(UUID repositoryId, PullRequestState state, Pageable pageable) {
        if (pageable.getPageSize() > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException("Page size must not exceed " + MAX_PAGE_SIZE);
        }
        requireRepository(repositoryId);
        Page<PullRequest> results = state == null
                ? pullRequestJpaRepository.findAllByRepository_Id(repositoryId, pageable)
                : pullRequestJpaRepository.findAllByRepository_IdAndState(repositoryId, state, pageable);
        return results.map(dtoMapper::toResponse);
    }

    @Transactional
    public PullRequestDetailResponse importPullRequest(UUID repositoryId, int number) {
        Repository repository = requirePublicRepository(repositoryId);
        if (number <= 0) {
            throw new IllegalArgumentException("Pull request number must be positive.");
        }
        GitHubPullRequestResponse remote = gitHubClient.getPullRequest(repository.getOwner(), repository.getName(), number);
        if (remote.number() != number) {
            throw new GitHubApiException("GitHub returned mismatched pull request identity.", 502);
        }
        PullRequest pullRequest = upsertMetadata(repository, remote);
        synchronizeDetails(repository, pullRequest);
        return detail(pullRequest);
    }

    @Transactional(readOnly = true)
    public PullRequestDetailResponse get(UUID pullRequestId) {
        return detail(requirePullRequest(pullRequestId));
    }

    @Transactional
    public PullRequestDetailResponse synchronize(UUID pullRequestId) {
        PullRequest pullRequest = requirePullRequest(pullRequestId);
        Repository repository = requirePublicRepository(pullRequest.getRepository().getId());
        GitHubPullRequestResponse remote = gitHubClient.getPullRequest(
                repository.getOwner(), repository.getName(), pullRequest.getNumber());
        gitHubMapper.update(pullRequest, remote);
        pullRequestJpaRepository.save(pullRequest);
        synchronizeDetails(repository, pullRequest);
        return detail(pullRequest);
    }

    @Transactional
    public RepositoryPullRequestSyncResponse synchronizeRepository(UUID repositoryId) {
        Repository repository = requirePublicRepository(repositoryId);
        int syncedCount = 0;
        int page = 1;
        boolean limitReached = false;
        while (syncedCount < MAX_REPOSITORY_SYNC_PULL_REQUESTS) {
            List<GitHubPullRequestResponse> remotePage = gitHubClient.listPullRequests(
                    repository.getOwner(), repository.getName(), page, PAGE_SIZE);
            if (remotePage.isEmpty()) {
                break;
            }
            for (GitHubPullRequestResponse remote : remotePage) {
                if (syncedCount >= MAX_REPOSITORY_SYNC_PULL_REQUESTS) {
                    limitReached = true;
                    break;
                }
                upsertMetadata(repository, remote);
                syncedCount++;
            }
            if (limitReached || remotePage.size() < PAGE_SIZE) {
                break;
            }
            page++;
        }
        if (syncedCount == MAX_REPOSITORY_SYNC_PULL_REQUESTS) {
            limitReached = true;
        }
        return new RepositoryPullRequestSyncResponse(repositoryId, syncedCount, limitReached);
    }

    private PullRequest upsertMetadata(Repository repository, GitHubPullRequestResponse remote) {
        Optional<PullRequest> byExternalId = pullRequestJpaRepository
                .findByRepository_IdAndExternalPullRequestId(repository.getId(), remote.id());
        Optional<PullRequest> byNumber = pullRequestJpaRepository
                .findByRepository_IdAndNumber(repository.getId(), remote.number());
        if (byExternalId.isPresent() && byNumber.isPresent() && !byExternalId.get().equals(byNumber.get())) {
            throw new DuplicatePullRequestException();
        }
        PullRequest existing = byExternalId.orElseGet(() -> byNumber.orElse(null));
        if (existing == null) {
            return pullRequestJpaRepository.save(gitHubMapper.create(repository, remote));
        }
        if (!existing.getExternalPullRequestId().equals(remote.id()) || !existing.getNumber().equals(remote.number())) {
            throw new DuplicatePullRequestException();
        }
        gitHubMapper.update(existing, remote);
        return pullRequestJpaRepository.save(existing);
    }

    private void synchronizeDetails(Repository repository, PullRequest pullRequest) {
        FileSnapshot files = fetchFiles(repository, pullRequest.getNumber(), pullRequest);
        CommitSnapshot commits = fetchCommits(repository, pullRequest.getNumber(), pullRequest);
        changedFileJpaRepository.deleteAllByPullRequest_Id(pullRequest.getId());
        commitJpaRepository.deleteAllByPullRequest_Id(pullRequest.getId());
        changedFileJpaRepository.saveAll(files.files());
        commitJpaRepository.saveAll(commits.commits());
        pullRequest.updateDetailSyncStatus(files.truncated(), commits.truncated());
        pullRequestJpaRepository.save(pullRequest);
    }

    private FileSnapshot fetchFiles(Repository repository, int number, PullRequest pullRequest) {
        List<PullRequestChangedFile> files = new ArrayList<>();
        int totalPatchChars = 0;
        boolean truncated = false;
        for (int page = 1; files.size() < MAX_CHANGED_FILES; page++) {
            List<GitHubPullRequestFileResponse> remotePage = gitHubClient.listChangedFiles(
                    repository.getOwner(), repository.getName(), number, page, PAGE_SIZE);
            if (remotePage.isEmpty()) {
                break;
            }
            for (GitHubPullRequestFileResponse remote : remotePage) {
                if (files.size() >= MAX_CHANGED_FILES) {
                    truncated = true;
                    break;
                }
                if (remote.filename() == null || remote.filename().isBlank() || remote.filename().length() > 1_024) {
                    truncated = true;
                    continue;
                }
                String normalizedStatus = remote.status() == null ? "" : remote.status().toLowerCase(Locale.ROOT);
                String status = validFileStatus(normalizedStatus) ? normalizedStatus : "unknown";
                String patch = remote.patch();
                boolean patchTruncated = false;
                if (patch != null && (patch.length() > MAX_PATCH_CHARS_PER_FILE
                        || patch.length() > MAX_TOTAL_PATCH_CHARS - totalPatchChars)) {
                    patch = PATCH_UNAVAILABLE;
                    patchTruncated = true;
                    truncated = true;
                } else if (patch != null) {
                    totalPatchChars += patch.length();
                }
                String previousFilename = remote.previousFilename() != null
                        && remote.previousFilename().length() <= 1_024 ? remote.previousFilename() : null;
                files.add(PullRequestChangedFile.create(pullRequest, remote.filename(), previousFilename, status,
                        Math.max(0, remote.additions()), Math.max(0, remote.deletions()), Math.max(0, remote.changes()),
                        remote.sha(), patch, patchTruncated));
            }
            if (files.size() >= MAX_CHANGED_FILES) {
                truncated = true;
                break;
            }
            if (remotePage.size() < PAGE_SIZE) {
                break;
            }
        }
        return new FileSnapshot(files, truncated);
    }

    private CommitSnapshot fetchCommits(Repository repository, int number, PullRequest pullRequest) {
        List<PullRequestCommit> commits = new ArrayList<>();
        boolean truncated = false;
        for (int page = 1; commits.size() < MAX_COMMITS; page++) {
            List<GitHubPullRequestCommitResponse> remotePage = gitHubClient.listCommits(
                    repository.getOwner(), repository.getName(), number, page, PAGE_SIZE);
            if (remotePage.isEmpty()) {
                break;
            }
            for (GitHubPullRequestCommitResponse remote : remotePage) {
                if (commits.size() >= MAX_COMMITS) {
                    truncated = true;
                    break;
                }
                if (remote.sha() == null || remote.sha().isBlank() || remote.sha().length() > 40
                        || remote.commit() == null || remote.commit().message() == null) {
                    truncated = true;
                    continue;
                }
                String authorLogin = remote.author() == null ? null : remote.author().login();
                if (authorLogin != null && authorLogin.length() > 39) {
                    authorLogin = null;
                }
                String htmlUrl = remote.htmlUrl() == null || remote.htmlUrl().isBlank()
                        ? "https://github.com/" + repository.getOwner() + "/" + repository.getName()
                        + "/commit/" + remote.sha() : remote.htmlUrl();
                commits.add(PullRequestCommit.create(pullRequest, remote.sha(), authorLogin,
                        remote.commit().message(), remote.commit().author() == null
                                ? null : remote.commit().author().date(), htmlUrl));
            }
            if (commits.size() >= MAX_COMMITS) {
                truncated = true;
                break;
            }
            if (remotePage.size() < PAGE_SIZE) {
                break;
            }
        }
        return new CommitSnapshot(commits, truncated);
    }

    private boolean validFileStatus(String status) {
        return status != null && List.of("added", "removed", "modified", "renamed", "copied", "changed")
                .contains(status.toLowerCase(Locale.ROOT));
    }

    private PullRequestDetailResponse detail(PullRequest pullRequest) {
        List<PullRequestChangedFile> files = changedFileJpaRepository
                .findAllByPullRequest_IdOrderByFilenameAsc(pullRequest.getId());
        List<PullRequestCommit> commits = commitJpaRepository
                .findAllByPullRequest_IdOrderByCommittedAtAsc(pullRequest.getId());
        return dtoMapper.toDetail(pullRequest, files, commits);
    }

    private Repository requireRepository(UUID id) {
        return repositoryJpaRepository.findById(id).orElseThrow(() -> new RepositoryNotFoundException(id));
    }

    private Repository requirePublicRepository(UUID id) {
        Repository repository = requireRepository(id);
        if (repository.getVisibility() != RepositoryVisibility.PUBLIC) {
            throw new GitHubPrivateRepositoryUnsupportedException();
        }
        return repository;
    }

    private PullRequest requirePullRequest(UUID id) {
        return pullRequestJpaRepository.findById(id).orElseThrow(() -> new PullRequestNotFoundException(id));
    }

    private record FileSnapshot(List<PullRequestChangedFile> files, boolean truncated) { }
    private record CommitSnapshot(List<PullRequestCommit> commits, boolean truncated) { }
}
