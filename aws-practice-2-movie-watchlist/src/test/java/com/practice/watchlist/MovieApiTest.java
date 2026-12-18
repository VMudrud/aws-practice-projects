package com.practice.watchlist;

import com.practice.watchlist.model.Movie;
import com.practice.watchlist.model.Rating;
import com.practice.watchlist.model.User;
import com.practice.watchlist.repository.MovieRepository;
import com.practice.watchlist.repository.RatingRepository;
import com.practice.watchlist.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Rating tests use their own movie (genre "Documentary") so seed averages and recommendations stay stable.
 */
@SpringBootTest
@AutoConfigureMockMvc
class MovieApiTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    MovieRepository movieRepository;

    @Autowired
    RatingRepository ratingRepository;

    @Autowired
    UserRepository userRepository;

    @Test
    void listMovies_byGenre_returnsOnlyThatGenreSortedByTitle() throws Exception {
        mockMvc.perform(get("/api/movies").param("genre", "crime"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].title", contains("Heat", "Pulp Fiction", "The Godfather")));
    }

    @Test
    void getMovie_unknownId_returns404() throws Exception {
        mockMvc.perform(get("/api/movies/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("MOVIE_NOT_FOUND"));
    }

    @Test
    void rateMovie_newRating_isVisibleOnTheMovie() throws Exception {
        Movie movie = newMovie("Rated once");
        User user = userRepository.save(new User("Rater"));

        rate(movie, user, 3)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.score").value(3));

        mockMvc.perform(get("/api/movies/" + movie.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ratingCount").value(1))
                .andExpect(jsonPath("$.averageScore").value(3.0));
    }

    @Test
    void rateMovie_againBySameUser_replacesTheScore() throws Exception {
        Movie movie = newMovie("Re-rated");
        User user = userRepository.save(new User("Changes mind"));
        ratingRepository.save(new Rating(movie, user.getId(), 2));

        rate(movie, user, 4).andExpect(status().isOk());

        mockMvc.perform(get("/api/movies/" + movie.getId()))
                .andExpect(jsonPath("$.ratingCount").value(1))
                .andExpect(jsonPath("$.averageScore").value(4.0));
    }

    @Test
    void rateMovie_withScoreAboveFive_returns400() throws Exception {
        Movie movie = newMovie("Too good");
        User user = userRepository.save(new User("Enthusiast"));

        rate(movie, user, 6)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"));
    }

    private ResultActions rate(Movie movie, User user, int score) throws Exception {
        return mockMvc.perform(post("/api/movies/" + movie.getId() + "/ratings")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"userId\": " + user.getId() + ", \"score\": " + score + "}"));
    }

    private Movie newMovie(String title) {
        return movieRepository.save(new Movie(title, "Documentary", 2020));
    }
}
