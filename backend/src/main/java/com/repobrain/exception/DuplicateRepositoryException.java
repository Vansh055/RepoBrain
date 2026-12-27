package com.repobrain.exception;

public class DuplicateRepositoryException extends RuntimeException {

    public DuplicateRepositoryException() {
        super("A repository with this GitHub identity is already registered");
    }
}
