package com.practice.issuetracker.model;

import java.util.Optional;

/**
 * Issue workflow, in order: {@code OPEN -> IN_PROGRESS -> DONE}.
 */
public enum IssueStatus {
    OPEN,
    IN_PROGRESS,
    DONE;

    /**
     * The status that follows this one in the workflow, or empty for the last status.
     */
    public Optional<IssueStatus> next() {
        IssueStatus[] all = values();
        return ordinal() + 1 < all.length ? Optional.of(all[ordinal() + 1]) : Optional.empty();
    }
}
