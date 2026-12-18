package com.practice.loanwallet.exception;

import org.springframework.http.HttpStatus;

public class InsufficientBalanceException extends ApiException {

    public InsufficientBalanceException(Long userId) {
        super(HttpStatus.CONFLICT, "INSUFFICIENT_BALANCE", "User " + userId + " has insufficient balance");
    }
}
