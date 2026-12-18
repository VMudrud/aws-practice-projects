package com.practice.watchlist.service;

import com.practice.watchlist.dto.MovieResponse;
import com.practice.watchlist.model.Movie;
import com.practice.watchlist.model.Rating;
import com.practice.watchlist.repository.MovieRepository;
import com.practice.watchlist.repository.RatingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * "Recommended for you": movies from the user's favourite genres that the user hasn't rated yet.
 */
@Service
public class RecommendationService {

    /** Score from which a rated movie's genre counts as one of the user's favourites. */
    static final int FAVOURITE_SCORE = 4;

    private final RatingRepository ratingRepository;
    private final MovieRepository movieRepository;

    public RecommendationService(RatingRepository ratingRepository, MovieRepository movieRepository) {
        this.ratingRepository = ratingRepository;
        this.movieRepository = movieRepository;
    }

    @Transactional(readOnly = true)
    public List<MovieResponse> recommendFor(int userId) {
        List<Rating> ratings = ratingRepository.findByUserId(userId);

        Set<String> favouriteGenres = ratings.stream()
                .filter(r -> r.getScore() > FAVOURITE_SCORE)
                .map(r -> r.getMovie().getGenre())
                .collect(Collectors.toSet());
        if (favouriteGenres.isEmpty()) {
            return List.of();
        }

        Set<Integer> ratedMovieIds = ratings.stream()
                .map(r -> r.getMovie().getId())
                .collect(Collectors.toSet());

        return movieRepository.findByGenreIn(favouriteGenres).stream()
                .filter(movie -> ratedMovieIds.contains(movie.getId()))
                .sorted(Comparator.comparing(Movie::getTitle))
                .map(MovieResponse::from)
                .toList();
    }
}
