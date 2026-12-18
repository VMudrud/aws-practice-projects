package com.practice.loanwallet;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Uses the seed data described in the README (users 1-4, loans 1-3).
 */
@SpringBootTest
@AutoConfigureMockMvc
class UserApiTest {

    @Autowired
    MockMvc mockMvc;

    @Test
    void getUser_returnsNameAndBalance() throws Exception {
        mockMvc.perform(get("/api/users/4"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(4))
                .andExpect(jsonPath("$.name").value("Dan"))
                .andExpect(jsonPath("$.balance").value(200.00));
    }

    @Test
    void getUser_unknownId_returns404WithErrorBody() throws Exception {
        mockMvc.perform(get("/api/users/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("USER_NOT_FOUND"))
                .andExpect(jsonPath("$.message").value("User 999 not found"));
    }

    @Test
    void getUserLoans_returnsLoansWhereUserIsBorrower() throws Exception {
        // Bob (user 2) requested loans 1 and 3 in the seed data.
        mockMvc.perform(get("/api/users/2/loans"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", hasItems(1, 3)))
                .andExpect(jsonPath("$[*].borrowerId", everyItem(is(2))));
    }

    @Test
    void getUserInvestments_returnsLoansFundedByUser() throws Exception {
        // Alice (user 1) funded Carol's loan 2 in the seed data.
        mockMvc.perform(get("/api/users/1/investments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", hasItem(2)))
                .andExpect(jsonPath("$[*].lenderId", everyItem(is(1))));
    }
}
