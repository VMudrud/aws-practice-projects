package com.practice.issuetracker;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Seed users: 1 Alice (ADMIN), 2 Bob, 3 Carol, 1042 Dave (MEMBER).
 * Seed issue 1 has three comments; tests that add comments use their own issue.
 */
@SpringBootTest
@AutoConfigureMockMvc
class CommentApiTest {

    static final String USER = "X-User-Id";

    @Autowired
    MockMvc mockMvc;

    @Test
    void listComments_firstPage_returnsOldestFirst() throws Exception {
        mockMvc.perform(get("/api/issues/1/comments").param("page", "1").param("size", "2").header(USER, "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].body",
                        contains("I can reproduce this on Chrome.", "Happens on Firefox too.")))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.totalItems").value(3))
                .andExpect(jsonPath("$.totalPages").value(2));
    }

    @Test
    void addComment_thenListComments_containsTheNewComment() throws Exception {
        long issueId = createIssue("3");

        mockMvc.perform(post("/api/issues/" + issueId + "/comments").header(USER, "3")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"body\": \"First!\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.authorId").value(3));

        mockMvc.perform(get("/api/issues/" + issueId + "/comments").header(USER, "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].body", hasItem("First!")))
                .andExpect(jsonPath("$.totalItems").value(1));
    }

    @Test
    void editComment_byAuthor_changesBodyAndKeepsAuthorAndCreatedAt() throws Exception {
        long issueId = createIssue("2");
        long commentId = addComment(issueId, "2", "Typo in this commnet");

        mockMvc.perform(put("/api/comments/" + commentId).header(USER, "2")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"body\": \"Typo in this comment\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.body").value("Typo in this comment"))
                .andExpect(jsonPath("$.authorId").value(2))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.editedAt").isNotEmpty());
    }

    @Test
    void editComment_byAnotherMember_returns403() throws Exception {
        long issueId = createIssue("2");
        long commentId = addComment(issueId, "2", "Bob's comment");

        mockMvc.perform(put("/api/comments/" + commentId).header(USER, "3")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"body\": \"Carol was here\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("FORBIDDEN"));
    }

    @Test
    void deleteComment_byItsAuthor_returns204() throws Exception {
        long issueId = createIssue("1042");
        long commentId = addComment(issueId, "1042", "Never mind, works now.");

        mockMvc.perform(delete("/api/comments/" + commentId).header(USER, "1042"))
                .andExpect(status().isNoContent());
    }

    @Test
    void deleteComment_byAdmin_returns204() throws Exception {
        long issueId = createIssue("3");
        long commentId = addComment(issueId, "3", "Off-topic comment");

        mockMvc.perform(delete("/api/comments/" + commentId).header(USER, "1"))
                .andExpect(status().isNoContent());
    }

    private long createIssue(String userId) throws Exception {
        String body = mockMvc.perform(post("/api/issues").header(USER, userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Issue for comments\", \"description\": \"\"}"))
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
}
