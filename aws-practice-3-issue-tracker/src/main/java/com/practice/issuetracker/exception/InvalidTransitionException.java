package com.practice.issuetracker.exception;

import com.practice.issuetracker.model.IssueStatus;

public class InvalidTransitionException extends RuntimeException {

    public InvalidTransitionException(IssueStatus from, IssueStatus to) {
        super("Cannot move issue from " + from + " to " + to);
    }
}
