package com.practice.loanwallet.model;

public enum LoanStatus {
    /** Created by the borrower, waiting for a lender. */
    REQUESTED,
    /** A lender has transferred the money; the borrower is paying it back. */
    FUNDED,
    /** Fully paid back. */
    REPAID
}
