package com.practice.loanwallet.dto;

/**
 * Error body returned for every 4xx/5xx response, e.g.
 * {@code {"error": "INSUFFICIENT_BALANCE", "message": "User 4 has insufficient balance"}}.
 */
public record ErrorResponse(String error, String message) {
}
