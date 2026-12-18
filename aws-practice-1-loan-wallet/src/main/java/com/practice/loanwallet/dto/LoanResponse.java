package com.practice.loanwallet.dto;

import com.practice.loanwallet.model.Loan;
import com.practice.loanwallet.model.LoanStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record LoanResponse(
        Long id,
        Long borrowerId,
        Long lenderId,
        BigDecimal amount,
        BigDecimal interestRatePercent,
        BigDecimal totalDue,
        BigDecimal remaining,
        LoanStatus status,
        Instant createdAt
) {
    public static LoanResponse from(Loan loan) {
        return new LoanResponse(
                loan.getId(),
                loan.getBorrowerId(),
                loan.getLenderId(),
                loan.getPrincipal(),
                loan.getInterestRatePercent(),
                loan.getTotalDue(),
                loan.getRemaining(),
                loan.getStatus(),
                loan.getCreatedAt());
    }
}
