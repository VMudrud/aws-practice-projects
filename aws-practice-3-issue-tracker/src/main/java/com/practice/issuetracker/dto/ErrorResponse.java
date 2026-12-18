package com.practice.issuetracker.dto;

/**
 * Error body returned for every 4xx/5xx response, e.g.
 * {@code {"error": "ISSUE_NOT_FOUND", "message": "Issue 42 not found"}}.
 */
public record ErrorResponse(String error, String message) {
}
