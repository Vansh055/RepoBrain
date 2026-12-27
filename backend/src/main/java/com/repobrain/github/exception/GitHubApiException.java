package com.repobrain.github.exception;

public class GitHubApiException extends RuntimeException {

    private final int statusCode;

    public GitHubApiException(int statusCode) {
        super("GitHub API returned an unsuccessful response.");
        this.statusCode = statusCode;
    }

    public GitHubApiException(String safeMessage, int statusCode) {
        super(safeMessage);
        this.statusCode = statusCode;
    }

    public int getStatusCode() {
        return statusCode;
    }
}
