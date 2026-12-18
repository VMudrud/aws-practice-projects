package com.practice.issuetracker.controller;

import com.practice.issuetracker.config.AuthInterceptor;
import com.practice.issuetracker.dto.CommentRequest;
import com.practice.issuetracker.dto.CommentResponse;
import com.practice.issuetracker.model.User;
import com.practice.issuetracker.service.CommentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/comments")
public class CommentController {

    private final CommentService commentService;

    public CommentController(CommentService commentService) {
        this.commentService = commentService;
    }

    @PutMapping("/{id}")
    public CommentResponse editComment(@PathVariable Long id,
                                       @Valid @RequestBody CommentRequest request,
                                       @RequestAttribute(AuthInterceptor.CURRENT_USER) User currentUser) {
        return commentService.editComment(id, request, currentUser);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteComment(@PathVariable Long id,
                              @RequestAttribute(AuthInterceptor.CURRENT_USER) User currentUser) {
        commentService.deleteComment(id, currentUser);
    }
}
