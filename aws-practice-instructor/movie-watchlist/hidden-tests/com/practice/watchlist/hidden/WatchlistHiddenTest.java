package com.practice.watchlist.hidden;

import com.practice.watchlist.model.Movie;
import com.practice.watchlist.model.User;
import com.practice.watchlist.model.Watchlist;
import com.practice.watchlist.repository.MovieRepository;
import com.practice.watchlist.repository.UserRepository;
import com.practice.watchlist.repository.WatchlistRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.List;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Hidden edge-case tests (instructor only).
 */
@SpringBootTest
@AutoConfigureMockMvc
class WatchlistHiddenTest {

    @Autowired MockMvc mockMvc;
    @Autowired UserRepository userRepository;
    @Autowired MovieRepository movieRepository;
    @Autowired WatchlistRepository watchlistRepository;

    // H1 - bug 1: Carol (3) adds The Matrix (2). Nobody else's watchlist matters.
    @Test
    void addToWatchlist_movieNotYetInThisUsersList_returns201() throws Exception {
        add(3, 2)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.items[*].movieId", contains(2)));
    }

    // H2 - bug 1: duplicate of an entry that was stored earlier (not added in this request sequence)
    @Test
    void addToWatchlist_duplicateOfStoredEntry_returns409WithBody() throws Exception {
        User user = userRepository.save(new User("Has Interstellar"));
        watchlistRepository.save(new Watchlist(user.getId(), List.of(3)));

        add(user.getId(), 3)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("ALREADY_IN_WATCHLIST"))
                .andExpect(jsonPath("$.message")
                        .value("Movie 3 is already in the watchlist of user " + user.getId()));
    }

    // H3 - bug 2: removing a movie whose id is larger than the list size
    @Test
    void removeFromWatchlist_onlyItem_leavesEmptyWatchlist() throws Exception {
        User user = userRepository.save(new User("Single item"));
        watchlistRepository.save(new Watchlist(user.getId(), List.of(9)));

        mockMvc.perform(delete("/api/users/" + user.getId() + "/watchlist/9"))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/users/" + user.getId() + "/watchlist"))
                .andExpect(jsonPath("$.items.length()").value(0));
    }

    // H4 - bug 3, second call site
    @Test
    void recommendations_unknownUser_returns404() throws Exception {
        mockMvc.perform(get("/api/users/999/recommendations"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("USER_NOT_FOUND"));
    }

    // H5 - bug 6: lower boundary
    @Test
    void rateMovie_scoreZero_returns400() throws Exception {
        Movie movie = newMovie("Zero");
        User user = userRepository.save(new User("Zero rater"));
        rate(movie.getId(), "{\"userId\": " + user.getId() + ", \"score\": 0}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"));
    }

    // H6 - bug 6: missing fields are a 400, not a 500
    @Test
    void rateMovie_missingScore_returns400() throws Exception {
        Movie movie = newMovie("No score");
        rate(movie.getId(), "{\"userId\": 4}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"));
    }

    // H7 - bug 4 at the upper boundary, plus averaging across two users
    @Test
    void rateMovie_scoreFive_isPersistedAndAveraged() throws Exception {
        Movie movie = newMovie("Five stars");
        User first = userRepository.save(new User("First"));
        User second = userRepository.save(new User("Second"));

        rate(movie.getId(), "{\"userId\": " + first.getId() + ", \"score\": 5}").andExpect(status().isOk());
        rate(movie.getId(), "{\"userId\": " + second.getId() + ", \"score\": 2}").andExpect(status().isOk());

        mockMvc.perform(get("/api/movies/" + movie.getId()))
                .andExpect(jsonPath("$.ratingCount").value(2))
                .andExpect(jsonPath("$.averageScore").value(3.5));
    }

    // H8 - bug 5: two favourite genres (a 4 and a 5), rated movies excluded, sorted by title
    @Test
    void recommendations_coverEveryFavouriteGenre() throws Exception {
        // Carol (3): The Matrix 4 (Sci-Fi), Toy Story 5 (Animation), The Godfather 1 (Crime)
        mockMvc.perform(get("/api/users/3/recommendations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].title",
                        contains("Arrival", "Inception", "Interstellar", "Spirited Away", "Up")));
    }

    // H9 - protects: an existing user without a watchlist gets an empty one, not 404
    @Test
    void getWatchlist_userWithoutWatchlist_returnsEmptyItems() throws Exception {
        User user = userRepository.save(new User("No list yet"));
        mockMvc.perform(get("/api/users/" + user.getId() + "/watchlist"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userName").value("No list yet"))
                .andExpect(jsonPath("$.items.length()").value(0));
    }

    // H10 - protects: rating for an unknown user
    @Test
    void rateMovie_unknownUser_returns404() throws Exception {
        rate(1, "{\"userId\": 999, \"score\": 3}")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("USER_NOT_FOUND"));
    }

    private ResultActions add(int userId, int movieId) throws Exception {
        return mockMvc.perform(post("/api/users/" + userId + "/watchlist")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"movieId\": " + movieId + "}"));
    }

    private ResultActions rate(int movieId, String json) throws Exception {
        return mockMvc.perform(post("/api/movies/" + movieId + "/ratings")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    private Movie newMovie(String title) {
        return movieRepository.save(new Movie(title, "Documentary", 2021));
    }
}
