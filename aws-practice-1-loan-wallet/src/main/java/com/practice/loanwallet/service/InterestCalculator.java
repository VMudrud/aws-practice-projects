package com.practice.loanwallet.service;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Flat-rate interest: {@code interest = principal * rate / 100}, charged once when the loan is created.
 */
@Component
public class InterestCalculator {

    private static final BigDecimal ONE_HUNDRED = BigDecimal.valueOf(100);
    private static final int MONEY_SCALE = 2;

    public BigDecimal interest(BigDecimal principal, BigDecimal ratePercent) {
        return principal.multiply(ratePercent).divide(ONE_HUNDRED, MONEY_SCALE, RoundingMode.HALF_UP);
    }

    public BigDecimal totalDue(BigDecimal principal, BigDecimal ratePercent) {
        return principal.add(interest(principal, ratePercent)).setScale(MONEY_SCALE, RoundingMode.HALF_EVEN);
    }
}
