package com.practice.watchlist.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record RatingRequest(
        @NotNull
        Integer userId,

        @NotNull
        @Min(1)
        @Max(5)
        Integer score
) {
}
