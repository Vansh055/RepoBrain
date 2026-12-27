package com.repobrain.github.exception;

public class GitHubUnavailableException extends RuntimeException {

    public GitHubUnavailableException() {
        super("GitHub is temporarily unavailable. Please retry later.");
    }
}
