package com.practice.issuetracker.dto;

import com.practice.issuetracker.model.IssueStatus;
import jakarta.validation.constraints.NotNull;

public record StatusChangeRequest(@NotNull IssueStatus status) {
}
