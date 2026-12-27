package com.repobrain.github.service;

import com.repobrain.entity.PullRequest;
import com.repobrain.entity.PullRequestState;
import com.repobrain.entity.Repository;
import com.repobrain.github.dto.GitHubPullRequestResponse;
import com.repobrain.github.exception.GitHubApiException;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class GitHubPullRequestMapper {

    public PullRequest create(Repository repository, GitHubPullRequestResponse response) {
        return PullRequest.create(repository, positiveId(response), positiveNumber(response), state(response),
                response.draft(), required(response.title(), "title"), response.body(), author(response),
                required(response.base() == null ? null : response.base().ref(), "base ref"),
                required(response.head() == null ? null : response.head().ref(), "head ref"),
                required(response.head() == null ? null : response.head().sha(), "head commit SHA"),
                required(response.createdAt(), "created timestamp"), required(response.updatedAt(), "updated timestamp"),
                response.closedAt(), response.mergedAt());
    }

    public void update(PullRequest pullRequest, GitHubPullRequestResponse response) {
        if (pullRequest.getExternalPullRequestId() != response.id()
                || pullRequest.getNumber() != response.number()) {
            throw new GitHubApiException("GitHub returned mismatched pull request identity.", 502);
        }
        pullRequest.updateMetadata(state(response), response.draft(), required(response.title(), "title"),
                response.body(), author(response),
                required(response.base() == null ? null : response.base().ref(), "base ref"),
                required(response.head() == null ? null : response.head().ref(), "head ref"),
                required(response.head() == null ? null : response.head().sha(), "head commit SHA"),
                required(response.createdAt(), "created timestamp"), required(response.updatedAt(), "updated timestamp"),
                response.closedAt(), response.mergedAt());
    }

    private long positiveId(GitHubPullRequestResponse response) {
        if (response.id() <= 0) {
            throw new GitHubApiException("GitHub returned invalid pull request metadata.", 502);
        }
        return response.id();
    }

    private int positiveNumber(GitHubPullRequestResponse response) {
        if (response.number() <= 0) {
            throw new GitHubApiException("GitHub returned invalid pull request metadata.", 502);
        }
        return response.number();
    }

    private PullRequestState state(GitHubPullRequestResponse response) {
        if (response.mergedAt() != null) {
            return PullRequestState.MERGED;
        }
        if ("open".equalsIgnoreCase(response.state())) {
            return PullRequestState.OPEN;
        }
        if ("closed".equalsIgnoreCase(response.state())) {
            return PullRequestState.CLOSED;
        }
        throw new GitHubApiException("GitHub returned an unsupported pull request state.", 502);
    }

    private String author(GitHubPullRequestResponse response) {
        return response.user() == null || response.user().login() == null
                || response.user().login().isBlank() ? "deleted-user" : response.user().login();
    }

    private String required(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new GitHubApiException("GitHub returned incomplete pull request " + field + ".", 502);
        }
        return value;
    }

    private Instant required(Instant value, String field) {
        if (value == null) {
            throw new GitHubApiException("GitHub returned incomplete pull request " + field + ".", 502);
        }
        return value;
    }
}
