package com.practice.issuetracker.exception;

/**
 * The caller is known but is not allowed to perform the action.
 */
public class ForbiddenException extends RuntimeException {

    public ForbiddenException(String message) {
        super(message);
    }
}
