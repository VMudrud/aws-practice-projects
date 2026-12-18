package com.practice.loanwallet.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record CreateLoanRequest(
        @NotNull
        Long borrowerId,

        @NotNull
        @DecimalMin("10.00")
        @DecimalMax("10000.00")
        @Digits(integer = 5, fraction = 2)
        BigDecimal principal,

        @NotNull
        @DecimalMin("0.00")
        @DecimalMax("30.00")
        BigDecimal interestRatePercent
) {
}
