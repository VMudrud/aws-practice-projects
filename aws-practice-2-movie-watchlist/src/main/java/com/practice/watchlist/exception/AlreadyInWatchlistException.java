package com.practice.watchlist.exception;

public class AlreadyInWatchlistException extends RuntimeException {

    public AlreadyInWatchlistException(int userId, int movieId) {
        super("Movie " + movieId + " is already in the watchlist of user " + userId);
    }
}
