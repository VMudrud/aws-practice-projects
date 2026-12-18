package com.practice.watchlist.controller;

import com.practice.watchlist.dto.AddToWatchlistRequest;
import com.practice.watchlist.dto.MovieResponse;
import com.practice.watchlist.dto.WatchlistResponse;
import com.practice.watchlist.service.RecommendationService;
import com.practice.watchlist.service.WatchlistService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Per-user endpoints: watchlist and recommendations.
 */
@RestController
@RequestMapping("/api/users/{userId}")
public class UserController {

    private final WatchlistService watchlistService;
    private final RecommendationService recommendationService;

    public UserController(WatchlistService watchlistService, RecommendationService recommendationService) {
        this.watchlistService = watchlistService;
        this.recommendationService = recommendationService;
    }

    @GetMapping("/watchlist")
    public WatchlistResponse getWatchlist(@PathVariable int userId) {
        return watchlistService.getWatchlist(userId);
    }

    @PostMapping("/watchlist")
    @ResponseStatus(HttpStatus.CREATED)
    public WatchlistResponse addToWatchlist(@PathVariable int userId,
                                            @Valid @RequestBody AddToWatchlistRequest request) {
        return watchlistService.addMovie(userId, request.movieId());
    }

    @DeleteMapping("/watchlist/{movieId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeFromWatchlist(@PathVariable int userId, @PathVariable int movieId) {
        watchlistService.removeMovie(userId, movieId);
    }

    @GetMapping("/recommendations")
    public List<MovieResponse> recommendations(@PathVariable int userId) {
        return recommendationService.recommendFor(userId);
    }
}
