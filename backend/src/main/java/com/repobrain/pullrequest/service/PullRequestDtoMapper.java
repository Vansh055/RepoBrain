package com.repobrain.pullrequest.service;

import com.repobrain.entity.PullRequest;
import com.repobrain.entity.PullRequestChangedFile;
import com.repobrain.entity.PullRequestCommit;
import com.repobrain.pullrequest.dto.PullRequestChangedFileResponse;
import com.repobrain.pullrequest.dto.PullRequestCommitResponse;
import com.repobrain.pullrequest.dto.PullRequestDetailResponse;
import com.repobrain.pullrequest.dto.PullRequestResponse;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class PullRequestDtoMapper {

    public PullRequestResponse toResponse(PullRequest pullRequest) {
        return new PullRequestResponse(pullRequest.getId(), pullRequest.getRepository().getId(),
                pullRequest.getExternalPullRequestId(), pullRequest.getNumber(), pullRequest.getState(),
                pullRequest.isDraft(), pullRequest.getTitle(), pullRequest.getBody(), pullRequest.getAuthorLogin(),
                pullRequest.getBaseRef(), pullRequest.getHeadRef(), pullRequest.getHeadCommitSha(),
                pullRequest.getGithubCreatedAt(), pullRequest.getGithubUpdatedAt(), pullRequest.getClosedAt(),
                pullRequest.getMergedAt(), pullRequest.isFilesTruncated(), pullRequest.isCommitsTruncated(),
                pullRequest.getCreatedAt(), pullRequest.getUpdatedAt());
    }

    public PullRequestDetailResponse toDetail(
            PullRequest pullRequest, List<PullRequestChangedFile> files, List<PullRequestCommit> commits) {
        return new PullRequestDetailResponse(toResponse(pullRequest), files.stream().map(this::toResponse).toList(),
                commits.stream().map(this::toResponse).toList());
    }

    private PullRequestChangedFileResponse toResponse(PullRequestChangedFile file) {
        return new PullRequestChangedFileResponse(file.getId(), file.getFilename(), file.getPreviousFilename(),
                file.getStatus(), file.getAdditions(), file.getDeletions(), file.getChanges(), file.getBlobSha(),
                file.getPatch(), file.isPatchTruncated());
    }

    private PullRequestCommitResponse toResponse(PullRequestCommit commit) {
        return new PullRequestCommitResponse(commit.getId(), commit.getCommitSha(), commit.getAuthorLogin(),
                commit.getMessage(), commit.getCommittedAt(), commit.getHtmlUrl());
    }
}
