package com.practice.loanwallet;

import com.practice.loanwallet.model.Loan;
import com.practice.loanwallet.model.LoanStatus;
import com.practice.loanwallet.model.User;
import com.practice.loanwallet.repository.LoanRepository;
import com.practice.loanwallet.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests that move money create their own users and loans, so they don't depend on each other.
 */
@SpringBootTest
@AutoConfigureMockMvc
class LoanApiTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    UserRepository userRepository;

    @Autowired
    LoanRepository loanRepository;

    // ---------------------------------------------------------------- create

    @Test
    void createLoan_withValidRequest_returns201WithTotalDue() throws Exception {
        mockMvc.perform(post("/api/loans")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"borrowerId": 2, "amount": 102.50, "interestRatePercent": 5}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.borrowerId").value(2))
                .andExpect(jsonPath("$.amount").value(102.50))
                .andExpect(jsonPath("$.totalDue").value(107.62))
                .andExpect(jsonPath("$.remaining").value(107.62))
                .andExpect(jsonPath("$.status").value("REQUESTED"));
    }

    // ---------------------------------------------------------------- fund

    @Test
    void fundLoan_success_movesMoneyAndMarksFunded() throws Exception {
        User lender = newUser("Lender", "1000.00");
        User borrower = newUser("Borrower", "600.00");
        Loan loan = newRequestedLoan(borrower, "500.00");

        fund(loan, lender)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FUNDED"))
                .andExpect(jsonPath("$.lenderId").value(lender.getId()));

        assertThat(balanceOf(lender)).isEqualByComparingTo("500.00");
        assertThat(balanceOf(borrower)).isEqualByComparingTo("1100.00");
    }

    @Test
    void fundLoan_withInsufficientBalance_returns409() throws Exception {
        User lender = newUser("Poor lender", "100.00");
        User borrower = newUser("Borrower", "600.00");
        Loan loan = newRequestedLoan(borrower, "500.00");

        fund(loan, lender)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("INSUFFICIENT_BALANCE"))
                .andExpect(jsonPath("$.message").value("User " + lender.getId() + " has insufficient balance"));

        assertThat(balanceOf(lender)).isEqualByComparingTo("100.00");
    }

    @Test
    void fundLoan_whenBorrowerWalletWouldExceedLimit_returns422AndMovesNoMoney() throws Exception {
        User lender = newUser("Lender", "1000.00");
        User borrower = newUser("Almost full wallet", "49950.00");
        Loan loan = newRequestedLoan(borrower, "100.00");

        fund(loan, lender)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error").value("WALLET_LIMIT_EXCEEDED"));

        assertThat(balanceOf(lender)).isEqualByComparingTo("1000.00");
        assertThat(balanceOf(borrower)).isEqualByComparingTo("49950.00");
        assertThat(loanRepository.findById(loan.getId()).orElseThrow().getStatus()).isEqualTo(LoanStatus.REQUESTED);
    }

    @Test
    void fundLoan_alreadyFunded_returns409() throws Exception {
        // Loan 2 is already funded in the seed data; Dan (user 4) tries to fund it again.
        mockMvc.perform(post("/api/loans/2/fund")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"lenderId": 4}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("LOAN_NOT_FUNDABLE"));
    }

    @Test
    void fundLoan_byTheBorrower_returns422() throws Exception {
        User borrower = newUser("Borrower", "5000.00");
        Loan loan = newRequestedLoan(borrower, "500.00");

        fund(loan, borrower)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error").value("SELF_FUNDING"));
    }

    // ---------------------------------------------------------------- repay

    @Test
    void repay_fullRemaining_marksLoanRepaid() throws Exception {
        User lender = newUser("Lender", "0.00");
        User borrower = newUser("Borrower", "500.00");
        Loan loan = newFundedLoan(borrower, lender, "100.00", "110.00");

        repay(loan, "110.00")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.remaining").value(0))
                .andExpect(jsonPath("$.status").value("REPAID"));

        assertThat(balanceOf(borrower)).isEqualByComparingTo("390.00");
        assertThat(balanceOf(lender)).isEqualByComparingTo("110.00");
    }

    @Test
    void repay_moreThanRemaining_returns422() throws Exception {
        User lender = newUser("Lender", "0.00");
        User borrower = newUser("Borrower", "500.00");
        Loan loan = newFundedLoan(borrower, lender, "100.00", "110.00");

        repay(loan, "150.00")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error").value("OVERPAYMENT"));

        assertThat(balanceOf(borrower)).isEqualByComparingTo("500.00");
    }

    // ---------------------------------------------------------------- helpers

    private ResultActions fund(Loan loan, User lender) throws Exception {
        return mockMvc.perform(post("/api/loans/" + loan.getId() + "/fund")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"lenderId\": " + lender.getId() + "}"));
    }

    private ResultActions repay(Loan loan, String amount) throws Exception {
        return mockMvc.perform(post("/api/loans/" + loan.getId() + "/repayments")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"amount\": " + amount + "}"));
    }

    private User newUser(String name, String balance) {
        return userRepository.save(new User(name, new BigDecimal(balance)));
    }

    private Loan newRequestedLoan(User borrower, String principal) {
        BigDecimal amount = new BigDecimal(principal);
        return loanRepository.save(new Loan(borrower.getId(), amount, new BigDecimal("0.00"), amount));
    }

    private Loan newFundedLoan(User borrower, User lender, String principal, String totalDue) {
        Loan loan = new Loan(borrower.getId(), new BigDecimal(principal), new BigDecimal("10.00"),
                new BigDecimal(totalDue));
        loan.markFunded(lender.getId());
        return loanRepository.save(loan);
    }

    private BigDecimal balanceOf(User user) {
        return userRepository.findById(user.getId()).orElseThrow().getBalance();
    }
}
