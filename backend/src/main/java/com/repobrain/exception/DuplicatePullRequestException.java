package com.repobrain.exception;

public class DuplicatePullRequestException extends RuntimeException {
    public DuplicatePullRequestException() {
        super("GitHub returned conflicting pull request identity for this repository.");
    }
}
