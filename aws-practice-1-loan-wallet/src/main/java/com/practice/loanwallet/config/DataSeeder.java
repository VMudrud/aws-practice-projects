package com.practice.loanwallet.config;

import com.practice.loanwallet.model.Loan;
import com.practice.loanwallet.model.User;
import com.practice.loanwallet.repository.LoanRepository;
import com.practice.loanwallet.repository.UserRepository;
import com.practice.loanwallet.service.InterestCalculator;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * Seeds a small, fixed data set so the API can be explored right after start-up (see README, "Seed data").
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final LoanRepository loanRepository;
    private final InterestCalculator interestCalculator;

    public DataSeeder(UserRepository userRepository,
                      LoanRepository loanRepository,
                      InterestCalculator interestCalculator) {
        this.userRepository = userRepository;
        this.loanRepository = loanRepository;
        this.interestCalculator = interestCalculator;
    }

    @Override
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }
        User alice = userRepository.save(new User("Alice", money("4000.00")));
        User bob = userRepository.save(new User("Bob", money("300.00")));
        User carol = userRepository.save(new User("Carol", money("2000.00")));
        userRepository.save(new User("Dan", money("200.00")));

        loanRepository.save(newLoan(bob, "500.00", "5.00"));

        Loan carolsLoan = newLoan(carol, "1000.00", "8.00");
        carolsLoan.markFunded(alice.getId());
        loanRepository.save(carolsLoan);

        loanRepository.save(newLoan(bob, "250.00", "4.00"));
    }

    private Loan newLoan(User borrower, String principal, String rate) {
        BigDecimal amount = money(principal);
        BigDecimal ratePercent = money(rate);
        return new Loan(borrower.getId(), amount, ratePercent, interestCalculator.totalDue(amount, ratePercent));
    }

    private static BigDecimal money(String value) {
        return new BigDecimal(value);
    }
}
