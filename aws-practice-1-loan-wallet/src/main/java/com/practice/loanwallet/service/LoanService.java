package com.practice.loanwallet.service;

import com.practice.loanwallet.dto.CreateLoanRequest;
import com.practice.loanwallet.dto.FundLoanRequest;
import com.practice.loanwallet.dto.LoanResponse;
import com.practice.loanwallet.exception.BusinessRuleException;
import com.practice.loanwallet.exception.InsufficientBalanceException;
import com.practice.loanwallet.exception.InvalidLoanStateException;
import com.practice.loanwallet.exception.NotFoundException;
import com.practice.loanwallet.model.Loan;
import com.practice.loanwallet.model.LoanStatus;
import com.practice.loanwallet.model.User;
import com.practice.loanwallet.repository.LoanRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class LoanService {

    private final LoanRepository loanRepository;
    private final UserService userService;
    private final WalletService walletService;
    private final InterestCalculator interestCalculator;

    public LoanService(LoanRepository loanRepository,
                       UserService userService,
                       WalletService walletService,
                       InterestCalculator interestCalculator) {
        this.loanRepository = loanRepository;
        this.userService = userService;
        this.walletService = walletService;
        this.interestCalculator = interestCalculator;
    }

    @Transactional
    public LoanResponse createLoan(CreateLoanRequest request) {
        User borrower = userService.requireUser(request.borrowerId());
        BigDecimal totalDue = interestCalculator.totalDue(request.principal(), request.interestRatePercent());
        Loan loan = new Loan(borrower.getId(), request.principal(), request.interestRatePercent(), totalDue);
        return LoanResponse.from(loanRepository.save(loan));
    }

    @Transactional(readOnly = true)
    public LoanResponse getLoan(Long id) {
        return LoanResponse.from(requireLoan(id));
    }

    /** Loans shown on the user's "My loans" page. */
    @Transactional(readOnly = true)
    public List<LoanResponse> loansOfUser(Long userId) {
        userService.requireUser(userId);
        return loanRepository.findByLenderIdOrderByIdAsc(userId).stream()
                .map(LoanResponse::from)
                .toList();
    }

    /** Loans shown on the user's "My investments" page. */
    @Transactional(readOnly = true)
    public List<LoanResponse> investmentsOfUser(Long userId) {
        userService.requireUser(userId);
        return loanRepository.findByLenderIdOrderByIdAsc(userId).stream()
                .map(LoanResponse::from)
                .toList();
    }

    public LoanResponse fund(Long loanId, FundLoanRequest request) {
        Loan loan = requireLoan(loanId);
        User lender = userService.requireUser(request.lenderId());
        if (lender.getId().equals(loan.getBorrowerId())) {
            throw new BusinessRuleException("SELF_FUNDING", "Borrowers cannot fund their own loan");
        }
        return LoanResponse.from(fundLoan(loan, lender));
    }

    /**
     * Moves the principal from the lender's wallet to the borrower's wallet and marks the loan as funded.
     */
    @Transactional
    public Loan fundLoan(Loan loan, User lender) {
        loan.markFunded(lender.getId());
        User borrower = userService.requireUser(loan.getBorrowerId());

        if (borrower.getBalance().compareTo(loan.getPrincipal()) < 0) {
            throw new InsufficientBalanceException(lender.getId());
        }
        walletService.debit(lender, loan.getPrincipal());
        walletService.credit(borrower, loan.getPrincipal());
        return loanRepository.save(loan);
    }

    @Transactional
    public LoanResponse repay(Long loanId, BigDecimal amount) {
        Loan loan = requireLoan(loanId);
        if (loan.getStatus() != LoanStatus.FUNDED) {
            throw new InvalidLoanStateException("LOAN_NOT_ACTIVE", "Loan " + loanId + " is not active");
        }
        if (amount.compareTo(loan.getRemaining()) > 0) {
            throw new BusinessRuleException("OVERPAYMENT",
                    "Repayment exceeds remaining amount " + loan.getRemaining());
        }
        User borrower = userService.requireUser(loan.getBorrowerId());
        if (borrower.getBalance().compareTo(amount) < 0) {
            throw new InsufficientBalanceException(borrower.getId());
        }
        User lender = userService.requireUser(loan.getLenderId());

        walletService.debit(borrower, amount);
        walletService.credit(lender, amount);
        loan.applyRepayment(amount);
        return LoanResponse.from(loan);
    }

    private Loan requireLoan(Long id) {
        return loanRepository.findById(id).orElseThrow(() -> NotFoundException.loan(id));
    }
}
