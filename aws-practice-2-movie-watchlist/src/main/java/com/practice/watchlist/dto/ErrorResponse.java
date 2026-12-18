package com.practice.watchlist.dto;

/**
 * Error body returned for every 4xx/5xx response, e.g.
 * {@code {"error": "MOVIE_NOT_FOUND", "message": "Movie 42 not found"}}.
 */
public record ErrorResponse(String error, String message) {
}
