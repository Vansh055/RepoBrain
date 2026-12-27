package com.repobrain.github.exception;

import java.time.Duration;

public class GitHubRateLimitException extends GitHubApiException {

    private final Duration retryAfter;

    public GitHubRateLimitException(int statusCode, Duration retryAfter) {
        super("GitHub API rate limit exceeded. Please retry later.", statusCode);
        this.retryAfter = retryAfter;
    }

    public Duration getRetryAfter() {
        return retryAfter;
    }
}
