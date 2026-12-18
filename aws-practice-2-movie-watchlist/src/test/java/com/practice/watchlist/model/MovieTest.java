package com.practice.watchlist.model;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MovieTest {

    @Test
    void averageScore_isRoundedToOneDecimal() {
        Movie movie = new Movie("Test", "Drama", 2000);
        movie.getRatings().add(new Rating(movie, 1, 4));
        movie.getRatings().add(new Rating(movie, 2, 5));
        movie.getRatings().add(new Rating(movie, 3, 5));

        assertThat(movie.averageScore()).isEqualTo(4.7);
        assertThat(new Movie("Unrated", "Drama", 2000).averageScore()).isNull();
    }
}
