package com.practice.issuetracker.dto;

import com.practice.issuetracker.model.Comment;

import java.time.Instant;

public record CommentResponse(Long id, Long authorId, String body, Instant createdAt, Instant editedAt) {

    public static CommentResponse from(Comment comment) {
        return new CommentResponse(comment.getId(), comment.getAuthorId(), comment.getBody(),
                comment.getCreatedAt(), comment.getEditedAt());
    }
}
