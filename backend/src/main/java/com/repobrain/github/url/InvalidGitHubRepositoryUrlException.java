package com.repobrain.github.url;

public class InvalidGitHubRepositoryUrlException extends RuntimeException {

    public InvalidGitHubRepositoryUrlException() {
        super("Provide an HTTPS URL for a repository hosted on github.com.");
    }
}
