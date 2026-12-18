package com.practice.loanwallet.exception;

import org.springframework.http.HttpStatus;

/**
 * A well-formed request that breaks one of the business rules in the README (HTTP 422).
 */
public class BusinessRuleException extends ApiException {

    public BusinessRuleException(String errorCode, String message) {
        super(HttpStatus.UNPROCESSABLE_ENTITY, errorCode, message);
    }
}
