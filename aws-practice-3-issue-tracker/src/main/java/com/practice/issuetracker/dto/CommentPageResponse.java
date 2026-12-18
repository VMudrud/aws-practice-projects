package com.practice.issuetracker.dto;

import java.util.List;

/**
 * One page of an issue's comments. {@code page} is 1-based, as in the request.
 */
public record CommentPageResponse(
        List<CommentResponse> items,
        int page,
        int size,
        long totalItems,
        int totalPages
) {
}
