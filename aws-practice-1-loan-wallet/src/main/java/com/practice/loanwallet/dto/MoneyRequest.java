package com.practice.loanwallet.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/**
 * Body for endpoints that move a single amount of money (deposits and repayments).
 */
public record MoneyRequest(
        @NotNull
        @DecimalMin("0.01")
        @Digits(integer = 7, fraction = 2)
        BigDecimal amount
) {
}
