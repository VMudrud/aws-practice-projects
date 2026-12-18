package com.practice.watchlist.exception;

public class NotFoundException extends RuntimeException {

    private final String errorCode;

    private NotFoundException(String errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public static NotFoundException user(int userId) {
        return new NotFoundException("USER_NOT_FOUND", "User " + userId + " not found");
    }

    public static NotFoundException movie(int movieId) {
        return new NotFoundException("MOVIE_NOT_FOUND", "Movie " + movieId + " not found");
    }

    public static NotFoundException notInWatchlist(int userId, int movieId) {
        return new NotFoundException("NOT_IN_WATCHLIST",
                "Movie " + movieId + " is not in the watchlist of user " + userId);
    }

    public String getErrorCode() {
        return errorCode;
    }
}
