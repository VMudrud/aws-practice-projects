package com.practice.loanwallet.exception;

import org.springframework.http.HttpStatus;

public class NotFoundException extends ApiException {

    private NotFoundException(String errorCode, String message) {
        super(HttpStatus.NOT_FOUND, errorCode, message);
    }

    public static NotFoundException user(Long id) {
        return new NotFoundException("USER_NOT_FOUND", "User " + id + " not found");
    }

    public static NotFoundException loan(Long id) {
        return new NotFoundException("LOAN_NOT_FOUND", "Loan " + id + " not found");
    }
}
