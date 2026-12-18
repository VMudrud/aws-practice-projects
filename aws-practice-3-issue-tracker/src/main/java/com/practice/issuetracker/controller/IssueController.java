package com.practice.issuetracker.controller;

import com.practice.issuetracker.config.AuthInterceptor;
import com.practice.issuetracker.dto.CommentPageResponse;
import com.practice.issuetracker.dto.CommentRequest;
import com.practice.issuetracker.dto.CommentResponse;
import com.practice.issuetracker.dto.CreateIssueRequest;
import com.practice.issuetracker.dto.IssueResponse;
import com.practice.issuetracker.dto.StatusChangeRequest;
import com.practice.issuetracker.model.User;
import com.practice.issuetracker.service.CommentService;
import com.practice.issuetracker.service.IssueService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/issues")
public class IssueController {

    private final IssueService issueService;
    private final CommentService commentService;

    public IssueController(IssueService issueService, CommentService commentService) {
        this.issueService = issueService;
        this.commentService = commentService;
    }

    @GetMapping
    public List<IssueResponse> listIssues() {
        return issueService.listIssues();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public IssueResponse createIssue(@Valid @RequestBody CreateIssueRequest request,
                                     @RequestAttribute(AuthInterceptor.CURRENT_USER) User currentUser) {
        return issueService.createIssue(request, currentUser);
    }

    @GetMapping("/{id}")
    public IssueResponse getIssue(@PathVariable Long id) {
        return issueService.getIssue(id);
    }

    @PatchMapping("/{id}/status")
    public IssueResponse changeStatus(@PathVariable Long id,
                                      @Valid @RequestBody StatusChangeRequest request,
                                      @RequestAttribute(AuthInterceptor.CURRENT_USER) User currentUser) {
        return issueService.changeStatus(id, request.status(), currentUser);
    }

    @GetMapping("/{id}/comments")
    public CommentPageResponse listComments(@PathVariable Long id,
                                            @RequestParam(defaultValue = "1") @Min(1) int page,
                                            @RequestParam(defaultValue = "10") @Min(1) @Max(50) int size) {
        return commentService.listComments(id, page, size);
    }

    @PostMapping("/{id}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    public CommentResponse addComment(@PathVariable Long id,
                                      @Valid @RequestBody CommentRequest request,
                                      @RequestAttribute(AuthInterceptor.CURRENT_USER) User currentUser) {
        return commentService.addComment(id, request, currentUser);
    }
}
