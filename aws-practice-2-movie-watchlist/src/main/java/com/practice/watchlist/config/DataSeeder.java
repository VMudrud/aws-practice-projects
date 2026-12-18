package com.practice.watchlist.config;

import com.practice.watchlist.model.Movie;
import com.practice.watchlist.model.Rating;
import com.practice.watchlist.model.User;
import com.practice.watchlist.model.Watchlist;
import com.practice.watchlist.repository.MovieRepository;
import com.practice.watchlist.repository.RatingRepository;
import com.practice.watchlist.repository.UserRepository;
import com.practice.watchlist.repository.WatchlistRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Seeds the data set listed in the README ("Seed data").
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final MovieRepository movieRepository;
    private final RatingRepository ratingRepository;
    private final WatchlistRepository watchlistRepository;

    public DataSeeder(UserRepository userRepository,
                      MovieRepository movieRepository,
                      RatingRepository ratingRepository,
                      WatchlistRepository watchlistRepository) {
        this.userRepository = userRepository;
        this.movieRepository = movieRepository;
        this.ratingRepository = ratingRepository;
        this.watchlistRepository = watchlistRepository;
    }

    @Override
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }
        User alice = userRepository.save(new User("Alice"));
        User bob = userRepository.save(new User("Bob"));
        User carol = userRepository.save(new User("Carol"));
        userRepository.save(new User("Dave"));

        Movie inception = movie("Inception", "Sci-Fi", 2010);
        Movie matrix = movie("The Matrix", "Sci-Fi", 1999);
        Movie interstellar = movie("Interstellar", "Sci-Fi", 2014);
        Movie heat = movie("Heat", "Crime", 1995);
        Movie godfather = movie("The Godfather", "Crime", 1972);
        movie("Pulp Fiction", "Crime", 1994);
        Movie up = movie("Up", "Animation", 2009);
        Movie toyStory = movie("Toy Story", "Animation", 1995);
        movie("Arrival", "Sci-Fi", 2016);
        movie("Spirited Away", "Animation", 2001);

        rate(alice, inception, 5);
        rate(alice, up, 3);
        rate(bob, heat, 4);
        rate(bob, up, 2);
        rate(carol, matrix, 4);
        rate(carol, toyStory, 5);
        rate(carol, godfather, 1);

        watchlistRepository.save(new Watchlist(alice.getId(), List.of(matrix.getId(), interstellar.getId())));
        watchlistRepository.save(new Watchlist(bob.getId(), List.of(inception.getId(), interstellar.getId())));
    }

    private Movie movie(String title, String genre, int year) {
        return movieRepository.save(new Movie(title, genre, year));
    }

    private void rate(User user, Movie movie, int score) {
        ratingRepository.save(new Rating(movie, user.getId(), score));
    }
}
