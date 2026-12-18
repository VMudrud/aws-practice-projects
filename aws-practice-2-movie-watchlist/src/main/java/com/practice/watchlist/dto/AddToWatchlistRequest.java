package com.practice.watchlist.dto;

import jakarta.validation.constraints.NotNull;

public record AddToWatchlistRequest(@NotNull Integer movieId) {
}
