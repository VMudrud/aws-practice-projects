package com.practice.issuetracker.dto;

import com.practice.issuetracker.model.Comment;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Body for creating and for editing a comment.
 */
public record CommentRequest(@NotBlank @Size(max = 2000) String body) {

    public Comment toEntity() {
        Comment comment = new Comment();
        comment.setBody(body.trim());
        return comment;
    }
}
