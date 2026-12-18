package com.practice.loanwallet.exception;

import org.springframework.http.HttpStatus;

/**
 * The loan exists but is in a status that does not allow the requested operation.
 */
public class InvalidLoanStateException extends ApiException {

    public InvalidLoanStateException(String errorCode, String message) {
        super(HttpStatus.CONFLICT, errorCode, message);
    }
}
