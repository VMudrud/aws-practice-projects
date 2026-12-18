package com.practice.loanwallet.hidden;

import com.practice.loanwallet.model.Loan;
import com.practice.loanwallet.model.LoanStatus;
import com.practice.loanwallet.model.User;
import com.practice.loanwallet.repository.LoanRepository;
import com.practice.loanwallet.repository.UserRepository;
import com.practice.loanwallet.service.InterestCalculator;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Hidden edge-case tests (instructor only). Self-contained: creates its own users and loans.
 */
@SpringBootTest
@AutoConfigureMockMvc
class LoanWalletHiddenTest {

    @Autowired MockMvc mockMvc;
    @Autowired UserRepository userRepository;
    @Autowired LoanRepository loanRepository;
    @Autowired ObjectMapper objectMapper;

    // H1 - bug 1: boundary value of "amount" must be accepted
    @Test
    void createLoan_amountAtMinimum_returns201() throws Exception {
        createLoan(2L, "10.00", "0")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.amount").value(10.00))
                .andExpect(jsonPath("$.totalDue").value(10.00));
    }

    // H2 - protects validation: below the minimum is still rejected with the README body
    @Test
    void createLoan_amountBelowMinimum_returns400ValidationError() throws Exception {
        createLoan(2L, "9.99", "5")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"));
    }

    // H3 - bug 2: a user who only lends has no loans of their own
    @Test
    void getUserLoans_userWhoOnlyLends_returnsEmptyList() throws Exception {
        User lenderOnly = newUser("Lender only", "5000.00");
        User borrower = newUser("Borrower", "0.00");
        Loan loan = new Loan(borrower.getId(), new BigDecimal("100.00"), new BigDecimal("0.00"),
                new BigDecimal("100.00"));
        loan.markFunded(lenderOnly.getId());
        loan = loanRepository.save(loan);

        mockMvc.perform(get("/api/users/" + lenderOnly.getId() + "/loans"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        mockMvc.perform(get("/api/users/" + borrower.getId() + "/loans"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(loan.getId()));
    }

    // H4 - bug 3: funding with exactly the lender's balance is allowed (borrower has nothing)
    @Test
    void fundLoan_withExactlyTheLendersBalance_succeeds() throws Exception {
        User lender = newUser("Exact lender", "500.00");
        User borrower = newUser("Empty borrower", "0.00");
        Loan loan = newRequestedLoan(borrower, "500.00");

        fund(loan, lender)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FUNDED"));

        assertThat(balanceOf(lender)).isEqualByComparingTo("0.00");
        assertThat(balanceOf(borrower)).isEqualByComparingTo("500.00");
    }

    // H5 - bugs 3 + 4: a rejected funding leaves the loan untouched
    @Test
    void fundLoan_withInsufficientBalance_leavesLoanRequested() throws Exception {
        User lender = newUser("Poor lender", "50.00");
        User borrower = newUser("Rich borrower", "9000.00");
        Loan loan = newRequestedLoan(borrower, "400.00");

        fund(loan, lender).andExpect(status().isConflict());

        mockMvc.perform(get("/api/loans/" + loan.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REQUESTED"))
                .andExpect(jsonPath("$.lenderId").doesNotExist());
        assertThat(balanceOf(lender)).isEqualByComparingTo("50.00");
        assertThat(balanceOf(borrower)).isEqualByComparingTo("9000.00");
    }

    // H6 - bug 5: a repaid loan can't be funded; exact error body from the README
    @Test
    void fundLoan_repaidLoan_returns409WithErrorBody() throws Exception {
        User lender = newUser("Lender", "1000.00");
        User borrower = newUser("Borrower", "0.00");
        Loan loan = new Loan(borrower.getId(), new BigDecimal("100.00"), new BigDecimal("0.00"),
                new BigDecimal("100.00"));
        loan.markFunded(lender.getId());
        loan.applyRepayment(new BigDecimal("100.00"));
        loan = loanRepository.save(loan);
        User secondLender = newUser("Second lender", "1000.00");

        fund(loan, secondLender)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("LOAN_NOT_FUNDABLE"))
                .andExpect(jsonPath("$.message").value("Loan " + loan.getId() + " is not open for funding"));
        assertThat(balanceOf(secondLender)).isEqualByComparingTo("1000.00");
    }

    // H7 - bugs 1 + 6: paying exactly the totalDue shown at creation closes the loan
    @Test
    void repay_exactTotalDueFromCreation_marksLoanRepaid() throws Exception {
        User borrower = newUser("Borrower", "0.00");
        User lender = newUser("Lender", "1000.00");

        String body = createLoan(borrower.getId(), "102.50", "5")
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        JsonNode created = objectMapper.readTree(body);
        long loanId = created.get("id").asLong();
        assertThat(created.get("totalDue").decimalValue()).isEqualByComparingTo("107.62");

        mockMvc.perform(post("/api/loans/" + loanId + "/fund")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"lenderId\": " + lender.getId() + "}"))
                .andExpect(status().isOk());
        // borrower now has 102.50; top up so the full 107.62 can be paid
        mockMvc.perform(post("/api/users/" + borrower.getId() + "/deposits")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\": 5.12}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/loans/" + loanId + "/repayments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\": 107.62}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.remaining").value(0))
                .andExpect(jsonPath("$.status").value("REPAID"));
    }

    // H8 - protects the overpayment rule at the one-cent boundary
    @Test
    void repay_oneCentMoreThanRemaining_returns422() throws Exception {
        User lender = newUser("Lender", "0.00");
        User borrower = newUser("Borrower", "1000.00");
        Loan loan = new Loan(borrower.getId(), new BigDecimal("100.00"), new BigDecimal("5.00"),
                new BigDecimal("105.00"));
        loan.markFunded(lender.getId());
        loan = loanRepository.save(loan);

        mockMvc.perform(post("/api/loans/" + loan.getId() + "/repayments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\": 105.01}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error").value("OVERPAYMENT"));
        assertThat(loanRepository.findById(loan.getId()).orElseThrow().getStatus()).isEqualTo(LoanStatus.FUNDED);
    }

    // H9 - bug 6 at the unit level: a second half-cent case
    @Test
    void interest_halfCentRoundsToEven() {
        InterestCalculator calculator = new InterestCalculator();
        // 30.50 * 5% = 1.525 -> 1.52 ; 10.30 * 5% = 0.515 -> 0.52
        assertThat(calculator.totalDue(new BigDecimal("30.50"), new BigDecimal("5"))).isEqualByComparingTo("32.02");
        assertThat(calculator.totalDue(new BigDecimal("10.30"), new BigDecimal("5"))).isEqualByComparingTo("10.82");
    }

    // H10 - protects the wallet limit on deposits
    @Test
    void deposit_aboveWalletLimit_returns422AndKeepsBalance() throws Exception {
        User user = newUser("Saver", "49999.99");
        mockMvc.perform(post("/api/users/" + user.getId() + "/deposits")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\": 0.02}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error").value("WALLET_LIMIT_EXCEEDED"));
        assertThat(balanceOf(user)).isEqualByComparingTo("49999.99");
    }

    // ---------------------------------------------------------------- helpers

    private ResultActions createLoan(Long borrowerId, String amount, String rate) throws Exception {
        return mockMvc.perform(post("/api/loans")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"borrowerId\": " + borrowerId + ", \"amount\": " + amount
                        + ", \"interestRatePercent\": " + rate + "}"));
    }

    private ResultActions fund(Loan loan, User lender) throws Exception {
        return mockMvc.perform(post("/api/loans/" + loan.getId() + "/fund")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"lenderId\": " + lender.getId() + "}"));
    }

    private User newUser(String name, String balance) {
        return userRepository.save(new User(name, new BigDecimal(balance)));
    }

    private Loan newRequestedLoan(User borrower, String principal) {
        BigDecimal amount = new BigDecimal(principal);
        return loanRepository.save(new Loan(borrower.getId(), amount, new BigDecimal("0.00"), amount));
    }

    private BigDecimal balanceOf(User user) {
        return userRepository.findById(user.getId()).orElseThrow().getBalance();
    }
}
