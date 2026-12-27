package com.repobrain.pullrequest.dto;

import java.util.List;

public record PullRequestDetailResponse(
        PullRequestResponse pullRequest,
        List<PullRequestChangedFileResponse> changedFiles,
        List<PullRequestCommitResponse> commits) {

    public PullRequestDetailResponse {
        changedFiles = List.copyOf(changedFiles);
        commits = List.copyOf(commits);
    }
}
