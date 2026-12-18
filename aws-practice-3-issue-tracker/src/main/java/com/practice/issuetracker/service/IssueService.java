package com.practice.issuetracker.service;

import com.practice.issuetracker.dto.CreateIssueRequest;
import com.practice.issuetracker.dto.IssueResponse;
import com.practice.issuetracker.exception.InvalidTransitionException;
import com.practice.issuetracker.exception.NotFoundException;
import com.practice.issuetracker.model.Issue;
import com.practice.issuetracker.model.IssueStatus;
import com.practice.issuetracker.model.User;
import com.practice.issuetracker.repository.IssueRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class IssueService {

    private final IssueRepository issueRepository;

    public IssueService(IssueRepository issueRepository) {
        this.issueRepository = issueRepository;
    }

    @Transactional(readOnly = true)
    public List<IssueResponse> listIssues() {
        return issueRepository.findAllByOrderByIdAsc().stream().map(IssueResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public IssueResponse getIssue(Long id) {
        return IssueResponse.from(findIssue(id));
    }

    @Transactional
    public IssueResponse createIssue(CreateIssueRequest request, User reporter) {
        Issue issue = new Issue(request.title().trim(), request.description(), reporter.getId());
        return IssueResponse.from(issueRepository.save(issue));
    }

    /**
     * Members move an issue forward through the workflow; admins may also move it back.
     */
    @Transactional
    public IssueResponse changeStatus(Long id, IssueStatus target, User currentUser) {
        Issue issue = findIssue(id);
        IssueStatus current = issue.getStatus();

        boolean forward = target.ordinal() >= current.ordinal();
        if (!forward && !currentUser.isAdmin()) {
            throw new InvalidTransitionException(current, target);
        }
        issue.setStatus(target);
        return IssueResponse.from(issue);
    }

    public Issue findIssue(Long id) {
        return issueRepository.findById(id).orElseThrow(() -> NotFoundException.issue(id));
    }
}
