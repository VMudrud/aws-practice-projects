package com.practice.issuetracker.model;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class IssueStatusTest {

    @Test
    void next_followsTheWorkflowAndEndsAtDone() {
        assertThat(IssueStatus.OPEN.next()).contains(IssueStatus.IN_PROGRESS);
        assertThat(IssueStatus.IN_PROGRESS.next()).contains(IssueStatus.DONE);
        assertThat(IssueStatus.DONE.next()).isEmpty();
    }
}
