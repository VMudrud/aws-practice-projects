package com.practice.watchlist.service;

import com.practice.watchlist.dto.MovieResponse;
import com.practice.watchlist.dto.RatingRequest;
import com.practice.watchlist.dto.RatingResponse;
import com.practice.watchlist.exception.NotFoundException;
import com.practice.watchlist.model.Movie;
import com.practice.watchlist.model.Rating;
import com.practice.watchlist.model.User;
import com.practice.watchlist.repository.MovieRepository;
import com.practice.watchlist.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class MovieService {

    private final MovieRepository movieRepository;
    private final UserRepository userRepository;

    public MovieService(MovieRepository movieRepository, UserRepository userRepository) {
        this.movieRepository = movieRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<MovieResponse> listMovies(String genre) {
        List<Movie> movies = (genre == null || genre.isBlank())
                ? movieRepository.findAllByOrderByTitleAsc()
                : movieRepository.findByGenreIgnoreCaseOrderByTitleAsc(genre.trim());
        return movies.stream().map(MovieResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public MovieResponse getMovie(int movieId) {
        return MovieResponse.from(findMovie(movieId));
    }

    /**
     * Creates the user's rating for the movie, or replaces the score if they rated it before.
     */
    @Transactional
    public RatingResponse rate(int movieId, RatingRequest request) {
        Movie movie = findMovie(movieId);
        User user = userRepository.findById(request.userId())
                .orElseThrow(() -> NotFoundException.user(request.userId()));

        Optional<Rating> existing = movie.getRatings().stream()
                .filter(r -> r.getUserId().equals(user.getId()))
                .findFirst();

        Rating rating;
        if (existing.isPresent()) {
            rating = existing.get();
            rating.changeScore(request.score());
        } else {
            rating = new Rating(movie, user.getId(), request.score());
            movie.getRatings().add(rating);
        }
        return new RatingResponse(movie.getId(), user.getId(), rating.getScore(),
                movie.averageScore(), movie.getRatings().size());
    }

    private Movie findMovie(int movieId) {
        return movieRepository.findById(movieId).orElseThrow(() -> NotFoundException.movie(movieId));
    }
}
