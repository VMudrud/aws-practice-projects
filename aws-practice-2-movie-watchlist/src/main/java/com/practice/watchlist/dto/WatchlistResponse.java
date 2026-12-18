package com.practice.watchlist.dto;

import com.practice.watchlist.model.Movie;

import java.util.List;

public record WatchlistResponse(Integer userId, String userName, List<Item> items) {

    public record Item(Integer movieId, String title, String genre) {

        public static Item from(Movie movie) {
            return new Item(movie.getId(), movie.getTitle(), movie.getGenre());
        }
    }
}
