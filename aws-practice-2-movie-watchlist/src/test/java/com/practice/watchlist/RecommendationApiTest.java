package com.practice.watchlist;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Uses the seed ratings from the README.
 */
@SpringBootTest
@AutoConfigureMockMvc
class RecommendationApiTest {

    @Autowired
    MockMvc mockMvc;

    @Test
    void recommendations_includeUnratedMoviesFromFavouriteGenre() throws Exception {
        // Bob (2) rated Heat (Crime) 4 and Up (Animation) 2 -> favourite genre: Crime.
        mockMvc.perform(get("/api/users/2/recommendations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].title", contains("Pulp Fiction", "The Godfather")));
    }

    @Test
    void recommendations_userWithoutRatings_returnsEmptyList() throws Exception {
        // Dave (4) has not rated anything.
        mockMvc.perform(get("/api/users/4/recommendations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }
}
