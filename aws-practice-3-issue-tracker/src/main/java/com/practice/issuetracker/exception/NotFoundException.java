package com.practice.issuetracker.exception;

public class NotFoundException extends RuntimeException {

    private final String errorCode;

    private NotFoundException(String errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public static NotFoundException issue(Long id) {
        return new NotFoundException("ISSUE_NOT_FOUND", "Issue " + id + " not found");
    }

    public static NotFoundException comment(Long id) {
        return new NotFoundException("COMMENT_NOT_FOUND", "Comment " + id + " not found");
    }

    public String getErrorCode() {
        return errorCode;
    }
}
