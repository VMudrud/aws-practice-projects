package com.practice.issuetracker.config;

import com.practice.issuetracker.model.Comment;
import com.practice.issuetracker.model.Issue;
import com.practice.issuetracker.model.IssueStatus;
import com.practice.issuetracker.model.Role;
import com.practice.issuetracker.model.User;
import com.practice.issuetracker.repository.CommentRepository;
import com.practice.issuetracker.repository.IssueRepository;
import com.practice.issuetracker.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;

/**
 * Seeds the data set listed in the README ("Seed data").
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final IssueRepository issueRepository;
    private final CommentRepository commentRepository;

    public DataSeeder(UserRepository userRepository,
                      IssueRepository issueRepository,
                      CommentRepository commentRepository) {
        this.userRepository = userRepository;
        this.issueRepository = issueRepository;
        this.commentRepository = commentRepository;
    }

    @Override
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }
        userRepository.save(new User(1L, "Alice", Role.ADMIN));
        userRepository.save(new User(2L, "Bob", Role.MEMBER));
        userRepository.save(new User(3L, "Carol", Role.MEMBER));
        userRepository.save(new User(1042L, "Dave", Role.MEMBER));

        Issue login = issueRepository.save(new Issue("Login page times out",
                "After 30 seconds the login page shows a gateway timeout.", 2L));
        Issue darkMode = new Issue("Add dark mode", "Users keep asking for it.", 3L);
        darkMode.setStatus(IssueStatus.IN_PROGRESS);
        issueRepository.save(darkMode);
        Issue typo = new Issue("Fix typo in footer", "\"Copyrigth\" should be \"Copyright\".", 1042L);
        typo.setStatus(IssueStatus.DONE);
        issueRepository.save(typo);

        Instant now = Instant.now();
        comment(login, 2L, "I can reproduce this on Chrome.", now.minus(Duration.ofHours(3)));
        comment(login, 3L, "Happens on Firefox too.", now.minus(Duration.ofHours(2)));
        comment(login, 1L, "Assigning to the platform team.", now.minus(Duration.ofHours(1)));
    }

    private void comment(Issue issue, Long authorId, String body, Instant createdAt) {
        Comment comment = new Comment();
        comment.setIssue(issue);
        comment.setAuthorId(authorId);
        comment.setBody(body);
        comment.setCreatedAt(createdAt);
        commentRepository.save(comment);
    }
}
