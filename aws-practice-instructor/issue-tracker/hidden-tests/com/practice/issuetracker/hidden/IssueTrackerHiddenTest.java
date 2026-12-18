package com.practice.issuetracker.hidden;

import com.jayway.jsonpath.JsonPath;
import com.practice.issuetracker.model.Role;
import com.practice.issuetracker.model.User;
import com.practice.issuetracker.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Hidden edge-case tests (instructor only). Adds directory users 200 and 201 (ids above the Long cache).
 */
@SpringBootTest
@AutoConfigureMockMvc
class IssueTrackerHiddenTest {

    static final String USER = "X-User-Id";

    @Autowired MockMvc mockMvc;
    @Autowired UserRepository userRepository;

    @BeforeEach
    void directoryUsers() {
        userRepository.save(new User(200L, "Hank", Role.MEMBER));
        userRepository.save(new User(201L, "Ivy", Role.MEMBER));
    }

    // H1 - bug 1: unknown user id -> 401 with the README body
    @Test
    void unknownUserId_returns401Unauthenticated() throws Exception {
        mockMvc.perform(get("/api/issues").header(USER, "999"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHENTICATED"));
    }

    // H2 - bug 1: garbage header -> 401
    @Test
    void nonNumericUserId_returns401() throws Exception {
        mockMvc.perform(get("/api/me").header(USER, "bob"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHENTICATED"));
    }

    // H3 - bug 2: the edit path, author id above 127
    @Test
    void editComment_byAuthorWithLargeId_returns200() throws Exception {
        long issueId = createIssue("200");
        long commentId = addComment(issueId, "200", "Hank's first draft");

        editComment(commentId, "200", "Hank's final text")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.body").value("Hank's final text"))
                .andExpect(jsonPath("$.authorId").value(200));
    }

    // H4 - protects bug 2's fix: a different large-id member is still forbidden (403, not 401)
    @Test
    void deleteComment_byOtherMemberWithLargeId_returns403() throws Exception {
        long issueId = createIssue("200");
        long commentId = addComment(issueId, "200", "Hank's comment");

        mockMvc.perform(delete("/api/comments/" + commentId).header(USER, "201"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("FORBIDDEN"));
    }

    // H5 - bug 4: "moving" to the current status is not a transition
    @Test
    void changeStatus_toSameStatusByMember_returns409() throws Exception {
        long issueId = createIssue("2");
        changeStatus(issueId, "IN_PROGRESS", "2").andExpect(status().isOk());

        changeStatus(issueId, "IN_PROGRESS", "2")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("INVALID_TRANSITION"))
                .andExpect(jsonPath("$.message").value("Cannot move issue from IN_PROGRESS to IN_PROGRESS"));
    }

    // H6 - protects: admins may move an issue back
    @Test
    void changeStatus_adminMovesDoneBackToOpen_returns200() throws Exception {
        long issueId = createIssue("2");
        changeStatus(issueId, "IN_PROGRESS", "2").andExpect(status().isOk());
        changeStatus(issueId, "DONE", "2").andExpect(status().isOk());

        changeStatus(issueId, "OPEN", "1")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OPEN"));
    }

    // H7 - bug 4: same-status rule applies to admins too
    @Test
    void changeStatus_toSameStatusByAdmin_returns409() throws Exception {
        long issueId = createIssue("1");
        changeStatus(issueId, "OPEN", "1").andExpect(status().isConflict());
    }

    // H8 - bugs 3 + 5: second page, oldest first, of comments added through the API
    @Test
    void listComments_secondPage_returnsTheNewestRemainder() throws Exception {
        long issueId = createIssue("3");
        addComment(issueId, "3", "one");
        addComment(issueId, "2", "two");
        addComment(issueId, "3", "three");

        mockMvc.perform(get("/api/issues/" + issueId + "/comments")
                        .param("page", "2").param("size", "2").header(USER, "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].body", contains("three")))
                .andExpect(jsonPath("$.page").value(2))
                .andExpect(jsonPath("$.totalItems").value(3));
        mockMvc.perform(get("/api/issues/" + issueId + "/comments").header(USER, "3"))
                .andExpect(jsonPath("$.items[*].body", contains("one", "two", "three")));
    }

    // H9 - bug 3: the issue's commentCount includes new comments
    @Test
    void getIssue_commentCountIncludesNewComments() throws Exception {
        long issueId = createIssue("2");
        addComment(issueId, "2", "a");
        addComment(issueId, "3", "b");

        mockMvc.perform(get("/api/issues/" + issueId).header(USER, "2"))
                .andExpect(jsonPath("$.commentCount").value(2));
    }

    // H10 - bug 6: editing twice keeps createdAt, moves editedAt, persists authorId
    @Test
    void editComment_twice_keepsCreatedAtAndAuthor() throws Exception {
        long issueId = createIssue("2");
        String created = mockMvc.perform(post("/api/issues/" + issueId + "/comments").header(USER, "2")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"body\": \"v1\"}"))
                .andReturn().getResponse().getContentAsString();
        long commentId = ((Number) JsonPath.read(created, "$.id")).longValue();
        Instant createdAt = instant(created, "$.createdAt");

        String first = editComment(commentId, "2", "v2").andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        Thread.sleep(5);
        String second = editComment(commentId, "2", "v3").andExpect(status().isOk())
                .andExpect(jsonPath("$.authorId").value(2))
                .andReturn().getResponse().getContentAsString();

        // DB timestamps have microsecond precision, so compare with a small tolerance
        assertThat(Duration.between(createdAt, instant(second, "$.createdAt")).abs())
                .isLessThan(Duration.ofMillis(1));
        assertThat(instant(second, "$.editedAt")).isAfter(instant(first, "$.editedAt"));
    }

    // ---------------------------------------------------------------- helpers

    private static Instant instant(String json, String path) {
        String value = JsonPath.read(json, path);
        assertThat(value).as(path).isNotNull();
        return Instant.parse(value);
    }

    private long createIssue(String userId) throws Exception {
        String body = mockMvc.perform(post("/api/issues").header(USER, userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Hidden test issue\", \"description\": \"\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    private long addComment(long issueId, String userId, String text) throws Exception {
        String body = mockMvc.perform(post("/api/issues/" + issueId + "/comments").header(USER, userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"body\": \"" + text + "\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    private ResultActions editComment(long commentId, String userId, String text) throws Exception {
        return mockMvc.perform(put("/api/comments/" + commentId).header(USER, userId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"body\": \"" + text + "\"}"));
    }

    private ResultActions changeStatus(long issueId, String status, String userId) throws Exception {
        return mockMvc.perform(patch("/api/issues/" + issueId + "/status").header(USER, userId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\": \"" + status + "\"}"));
    }
}
