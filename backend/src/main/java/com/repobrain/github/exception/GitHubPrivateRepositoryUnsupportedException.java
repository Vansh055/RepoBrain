package com.repobrain.github.exception;

public class GitHubPrivateRepositoryUnsupportedException extends RuntimeException {

    public GitHubPrivateRepositoryUnsupportedException() {
        super("Only public GitHub repositories are supported.");
    }
}
