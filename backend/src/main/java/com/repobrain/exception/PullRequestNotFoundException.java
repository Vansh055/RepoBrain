package com.repobrain.exception;

import java.util.UUID;

public class PullRequestNotFoundException extends RuntimeException {
    public PullRequestNotFoundException(UUID id) {
        super("Pull request was not found: " + id);
    }
}
