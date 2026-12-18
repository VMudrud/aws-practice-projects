package com.practice.loanwallet.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "loans")
public class Loan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long borrowerId;

    /** Null until the loan is funded. */
    private Long lenderId;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal principal;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal interestRatePercent;

    /** Principal plus flat interest; fixed when the loan is created. */
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal totalDue;

    /** What the borrower still has to pay back. */
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal remaining;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private LoanStatus status;

    @Column(nullable = false)
    private Instant createdAt;

    protected Loan() {
        // for JPA
    }

    public Loan(Long borrowerId, BigDecimal principal, BigDecimal interestRatePercent, BigDecimal totalDue) {
        this.borrowerId = borrowerId;
        this.principal = principal;
        this.interestRatePercent = interestRatePercent;
        this.totalDue = totalDue;
        this.remaining = totalDue;
        this.status = LoanStatus.REQUESTED;
        this.createdAt = Instant.now();
    }

    /**
     * Records the lender. Guards the entity against being funded twice.
     */
    public void markFunded(Long lenderId) {
        if (status != LoanStatus.REQUESTED) {
            throw new IllegalStateException("Loan " + id + " is already " + status.name().toLowerCase());
        }
        this.lenderId = lenderId;
        this.status = LoanStatus.FUNDED;
    }

    public void applyRepayment(BigDecimal amount) {
        this.remaining = remaining.subtract(amount);
        if (remaining.signum() == 0) {
            this.status = LoanStatus.REPAID;
        }
    }

    public Long getId() {
        return id;
    }

    public Long getBorrowerId() {
        return borrowerId;
    }

    public Long getLenderId() {
        return lenderId;
    }

    public BigDecimal getPrincipal() {
        return principal;
    }

    public BigDecimal getInterestRatePercent() {
        return interestRatePercent;
    }

    public BigDecimal getTotalDue() {
        return totalDue;
    }

    public BigDecimal getRemaining() {
        return remaining;
    }

    public LoanStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
