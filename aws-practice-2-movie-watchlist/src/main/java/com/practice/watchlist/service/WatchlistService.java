package com.practice.watchlist.service;

import com.practice.watchlist.dto.WatchlistResponse;
import com.practice.watchlist.exception.AlreadyInWatchlistException;
import com.practice.watchlist.exception.NotFoundException;
import com.practice.watchlist.model.Movie;
import com.practice.watchlist.model.User;
import com.practice.watchlist.model.Watchlist;
import com.practice.watchlist.repository.MovieRepository;
import com.practice.watchlist.repository.UserRepository;
import com.practice.watchlist.repository.WatchlistRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class WatchlistService {

    private final WatchlistRepository watchlistRepository;
    private final UserRepository userRepository;
    private final MovieRepository movieRepository;

    public WatchlistService(WatchlistRepository watchlistRepository,
                            UserRepository userRepository,
                            MovieRepository movieRepository) {
        this.watchlistRepository = watchlistRepository;
        this.userRepository = userRepository;
        this.movieRepository = movieRepository;
    }

    @Transactional(readOnly = true)
    public WatchlistResponse getWatchlist(int userId) {
        User user = userRepository.getReferenceById(userId);
        List<Integer> movieIds = watchlistRepository.findByUserId(user.getId())
                .map(Watchlist::getMovieIds)
                .orElse(List.of());
        return toResponse(user, movieIds);
    }

    @Transactional
    public WatchlistResponse addMovie(int userId, int movieId) {
        User user = findUser(userId);
        Movie movie = movieRepository.findById(movieId).orElseThrow(() -> NotFoundException.movie(movieId));

        if (watchlistRepository.existsByUserIdAndMovieId(movie.getId(), user.getId())) {
            throw new AlreadyInWatchlistException(userId, movieId);
        }
        Watchlist watchlist = watchlistRepository.findByUserId(userId)
                .orElseGet(() -> watchlistRepository.save(new Watchlist(userId)));
        watchlist.getMovieIds().add(movie.getId());
        return toResponse(user, watchlist.getMovieIds());
    }

    @Transactional
    public void removeMovie(int userId, int movieId) {
        findUser(userId);
        Watchlist watchlist = watchlistRepository.findByUserId(userId)
                .filter(w -> w.getMovieIds().contains(movieId))
                .orElseThrow(() -> NotFoundException.notInWatchlist(userId, movieId));
        watchlist.getMovieIds().remove(movieId);
    }

    private WatchlistResponse toResponse(User user, List<Integer> movieIds) {
        Map<Integer, Movie> moviesById = movieRepository.findAllById(movieIds).stream()
                .collect(Collectors.toMap(Movie::getId, Function.identity()));
        List<WatchlistResponse.Item> items = movieIds.stream()
                .map(moviesById::get)
                .map(WatchlistResponse.Item::from)
                .toList();
        return new WatchlistResponse(user.getId(), user.getName(), items);
    }

    private User findUser(int userId) {
        return userRepository.findById(userId).orElseThrow(() -> NotFoundException.user(userId));
    }
}
