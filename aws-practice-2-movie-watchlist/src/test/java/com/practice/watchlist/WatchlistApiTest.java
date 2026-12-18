package com.practice.watchlist;

import com.practice.watchlist.model.User;
import com.practice.watchlist.model.Watchlist;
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
 * Tests that change a watchlist use a freshly created user, so they don't affect the seed data.
 */
@SpringBootTest
@AutoConfigureMockMvc
class WatchlistApiTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    UserRepository userRepository;

    @Autowired
    WatchlistRepository watchlistRepository;

    @Test
    void getWatchlist_returnsMoviesInTheOrderTheyWereAdded() throws Exception {
        // Seed: Alice (1) added The Matrix (2), then Interstellar (3).
        mockMvc.perform(get("/api/users/1/watchlist"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(1))
                .andExpect(jsonPath("$.userName").value("Alice"))
                .andExpect(jsonPath("$.items[*].movieId", contains(2, 3)))
                .andExpect(jsonPath("$.items[0].title").value("The Matrix"));
    }

    @Test
    void getWatchlist_unknownUser_returns404() throws Exception {
        mockMvc.perform(get("/api/users/999/watchlist"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("USER_NOT_FOUND"))
                .andExpect(jsonPath("$.message").value("User 999 not found"));
    }

    @Test
    void addToWatchlist_sameMovieTwice_returns409() throws Exception {
        User user = newUser("Twice");

        add(user, 7).andExpect(status().isCreated());
        add(user, 7)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("ALREADY_IN_WATCHLIST"));

        mockMvc.perform(get("/api/users/" + user.getId() + "/watchlist"))
                .andExpect(jsonPath("$.items[*].movieId", contains(7)));
    }

    @Test
    void addToWatchlist_unknownMovie_returns404() throws Exception {
        User user = newUser("Unknown movie");

        add(user, 999)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("MOVIE_NOT_FOUND"));
    }

    @Test
    void removeFromWatchlist_removesOnlyThatMovie() throws Exception {
        User user = newUser("Remover");
        watchlistRepository.save(new Watchlist(user.getId(), List.of(3, 6, 1)));

        mockMvc.perform(delete("/api/users/" + user.getId() + "/watchlist/1"))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/users/" + user.getId() + "/watchlist"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].movieId", contains(3, 6)));
    }

    @Test
    void removeFromWatchlist_movieNotInWatchlist_returns404() throws Exception {
        User user = newUser("Nothing to remove");
        watchlistRepository.save(new Watchlist(user.getId(), List.of(4)));

        mockMvc.perform(delete("/api/users/" + user.getId() + "/watchlist/5"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("NOT_IN_WATCHLIST"));
    }

    private ResultActions add(User user, int movieId) throws Exception {
        return mockMvc.perform(post("/api/users/" + user.getId() + "/watchlist")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"movieId\": " + movieId + "}"));
    }

    private User newUser(String name) {
        return userRepository.save(new User(name));
    }
}
