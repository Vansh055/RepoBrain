package com.repobrain.github.exception;

public class GitHubRepositoryUnavailableException extends GitHubApiException {

    public GitHubRepositoryUnavailableException() {
        super("GitHub repository was not found or is unavailable.", 404);
    }
}
