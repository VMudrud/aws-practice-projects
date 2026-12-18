package com.practice.issuetracker;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Seed users: 1 Alice (ADMIN), 2 Bob, 3 Carol, 1042 Dave (MEMBER). Tests create their own issues.
 */
@SpringBootTest
@AutoConfigureMockMvc
class IssueApiTest {

    static final String USER = "X-User-Id";

    @Autowired
    MockMvc mockMvc;

    @Test
    void request_withoutUserHeader_returns401() throws Exception {
        mockMvc.perform(get("/api/issues"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHENTICATED"));
    }

    @Test
    void getMe_returnsTheCallingUser() throws Exception {
        mockMvc.perform(get("/api/me").header(USER, "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Carol"))
                .andExpect(jsonPath("$.role").value("MEMBER"));
    }

    @Test
    void getIssue_unknownId_returns404() throws Exception {
        mockMvc.perform(get("/api/issues/999").header(USER, "2"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("ISSUE_NOT_FOUND"));
    }

    @Test
    void createIssue_withBlankTitle_returns400() throws Exception {
        mockMvc.perform(post("/api/issues").header(USER, "2")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"   \", \"description\": \"x\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"));
    }

    @Test
    void changeStatus_toNextStatus_returns200() throws Exception {
        long issueId = createIssue("2");

        changeStatus(issueId, "IN_PROGRESS", "2")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.nextStatus").value("DONE"));
    }

    @Test
    void changeStatus_skippingAStatus_returns409() throws Exception {
        long issueId = createIssue("2");

        changeStatus(issueId, "DONE", "2")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("INVALID_TRANSITION"));

        mockMvc.perform(get("/api/issues/" + issueId).header(USER, "2"))
                .andExpect(jsonPath("$.status").value("OPEN"));
    }

    @Test
    void changeStatus_backwardsByMember_returns409() throws Exception {
        long issueId = createIssue("2");
        changeStatus(issueId, "IN_PROGRESS", "2").andExpect(status().isOk());

        changeStatus(issueId, "OPEN", "3")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("INVALID_TRANSITION"));
    }

    private long createIssue(String userId) throws Exception {
        String body = mockMvc.perform(post("/api/issues").header(USER, userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Test issue\", \"description\": \"created by a test\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    private ResultActions changeStatus(long issueId, String status, String userId) throws Exception {
        return mockMvc.perform(patch("/api/issues/" + issueId + "/status").header(USER, userId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\": \"" + status + "\"}"));
    }
}
