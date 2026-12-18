package com.practice.issuetracker.service;

import com.practice.issuetracker.dto.CommentPageResponse;
import com.practice.issuetracker.dto.CommentRequest;
import com.practice.issuetracker.dto.CommentResponse;
import com.practice.issuetracker.exception.ForbiddenException;
import com.practice.issuetracker.exception.NotFoundException;
import com.practice.issuetracker.model.Comment;
import com.practice.issuetracker.model.Issue;
import com.practice.issuetracker.model.User;
import com.practice.issuetracker.repository.CommentRepository;
import org.springframework.beans.BeanUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class CommentService {

    private final CommentRepository commentRepository;
    private final IssueService issueService;

    public CommentService(CommentRepository commentRepository, IssueService issueService) {
        this.commentRepository = commentRepository;
        this.issueService = issueService;
    }

    @Transactional(readOnly = true)
    public CommentPageResponse listComments(Long issueId, int page, int size) {
        issueService.findIssue(issueId);
        Page<Comment> result = commentRepository.findByIssueId(issueId,
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));
        return new CommentPageResponse(
                result.getContent().stream().map(CommentResponse::from).toList(),
                page,
                size,
                result.getTotalElements(),
                result.getTotalPages());
    }

    @Transactional
    public CommentResponse addComment(Long issueId, CommentRequest request, User author) {
        Issue issue = issueService.findIssue(issueId);

        Comment comment = request.toEntity();
        comment.setAuthorId(author.getId());
        comment.setCreatedAt(Instant.now());
        issue.getComments().add(comment);

        return CommentResponse.from(commentRepository.save(comment));
    }

    @Transactional
    public CommentResponse editComment(Long commentId, CommentRequest request, User currentUser) {
        Comment comment = findComment(commentId);
        if (comment.getAuthorId() != currentUser.getId() && !currentUser.isAdmin()) {
            throw new ForbiddenException("Only the author or an admin can edit this comment");
        }
        BeanUtils.copyProperties(request.toEntity(), comment, "id", "issue");
        return CommentResponse.from(comment);
    }

    @Transactional
    public void deleteComment(Long commentId, User currentUser) {
        Comment comment = findComment(commentId);
        boolean isAuthor = comment.getAuthorId() == currentUser.getId();
        if (!isAuthor && !currentUser.isAdmin()) {
            throw new ForbiddenException("Only the author or an admin can delete this comment");
        }
        commentRepository.delete(comment);
    }

    private Comment findComment(Long id) {
        return commentRepository.findById(id).orElseThrow(() -> NotFoundException.comment(id));
    }
}
