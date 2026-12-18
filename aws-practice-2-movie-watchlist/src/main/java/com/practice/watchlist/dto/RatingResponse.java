package com.practice.watchlist.dto;

/**
 * Result of rating a movie: the stored score plus the movie's new average.
 */
public record RatingResponse(Integer movieId, Integer userId, int score, Double averageScore, int ratingCount) {
}
