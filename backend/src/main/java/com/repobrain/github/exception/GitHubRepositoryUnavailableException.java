package com.repobrain.github.exception;

public class GitHubRepositoryUnavailableException extends GitHubApiException {

    public GitHubRepositoryUnavailableException() {
        super("GitHub repository or pull request was not found or is unavailable.", 404);
    }
}
