package com.practice.watchlist.dto;

import com.practice.watchlist.model.Movie;

public record MovieResponse(
        Integer id,
        String title,
        String genre,
        int releaseYear,
        Double averageScore,
        int ratingCount
) {
    public static MovieResponse from(Movie movie) {
        return new MovieResponse(movie.getId(), movie.getTitle(), movie.getGenre(), movie.getReleaseYear(),
                movie.averageScore(), movie.getRatings().size());
    }
}
