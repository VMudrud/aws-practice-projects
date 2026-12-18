package com.practice.issuetracker.exception;

/**
 * The caller could not be identified from the {@code X-User-Id} header.
 */
public class UnauthenticatedException extends RuntimeException {

    public UnauthenticatedException(String message) {
        super(message);
    }
}
