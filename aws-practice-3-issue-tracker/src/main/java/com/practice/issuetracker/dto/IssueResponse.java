package com.practice.issuetracker.dto;

import com.practice.issuetracker.model.Issue;
import com.practice.issuetracker.model.IssueStatus;

import java.time.Instant;

public record IssueResponse(
        Long id,
        String title,
        String description,
        IssueStatus status,
        IssueStatus nextStatus,
        Long reporterId,
        int commentCount,
        Instant createdAt
) {
    public static IssueResponse from(Issue issue) {
        return new IssueResponse(
                issue.getId(),
                issue.getTitle(),
                issue.getDescription(),
                issue.getStatus(),
                issue.getStatus().next().orElse(null),
                issue.getReporterId(),
                issue.getComments().size(),
                issue.getCreatedAt());
    }
}
