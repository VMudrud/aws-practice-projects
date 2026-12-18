package com.practice.watchlist.controller;

import com.practice.watchlist.dto.MovieResponse;
import com.practice.watchlist.dto.RatingRequest;
import com.practice.watchlist.dto.RatingResponse;
import com.practice.watchlist.service.MovieService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/movies")
public class MovieController {

    private final MovieService movieService;

    public MovieController(MovieService movieService) {
        this.movieService = movieService;
    }

    @GetMapping
    public List<MovieResponse> listMovies(@RequestParam(required = false) String genre) {
        return movieService.listMovies(genre);
    }

    @GetMapping("/{movieId}")
    public MovieResponse getMovie(@PathVariable int movieId) {
        return movieService.getMovie(movieId);
    }

    @PostMapping("/{movieId}/ratings")
    public RatingResponse rate(@PathVariable int movieId, @RequestBody RatingRequest request) {
        return movieService.rate(movieId, request);
    }
}
