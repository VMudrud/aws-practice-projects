package com.practice.loanwallet.service;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class InterestCalculatorTest {

    private final InterestCalculator calculator = new InterestCalculator();

    @Test
    void totalDue_addsFlatInterest() {
        assertThat(calculator.totalDue(new BigDecimal("1000.00"), new BigDecimal("8")))
                .isEqualByComparingTo("1080.00");
    }

    @Test
    void totalDue_roundsHalfCentToEven() {
        // 102.50 * 5% = 5.125 -> 5.12 (banker's rounding, see README "Money")
        assertThat(calculator.totalDue(new BigDecimal("102.50"), new BigDecimal("5")))
                .isEqualByComparingTo("107.62");
    }
}
