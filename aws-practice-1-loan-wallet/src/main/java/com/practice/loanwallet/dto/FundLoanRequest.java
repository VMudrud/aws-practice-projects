package com.practice.loanwallet.dto;

import jakarta.validation.constraints.NotNull;

public record FundLoanRequest(@NotNull Long lenderId) {
}
