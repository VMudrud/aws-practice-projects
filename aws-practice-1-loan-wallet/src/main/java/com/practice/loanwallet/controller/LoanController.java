package com.practice.loanwallet.controller;

import com.practice.loanwallet.dto.CreateLoanRequest;
import com.practice.loanwallet.dto.FundLoanRequest;
import com.practice.loanwallet.dto.LoanResponse;
import com.practice.loanwallet.dto.MoneyRequest;
import com.practice.loanwallet.service.LoanService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequestMapping("/api/loans")
public class LoanController {

    private final LoanService loanService;

    public LoanController(LoanService loanService) {
        this.loanService = loanService;
    }

    @PostMapping
    public ResponseEntity<LoanResponse> createLoan(@Valid @RequestBody CreateLoanRequest request) {
        LoanResponse loan = loanService.createLoan(request);
        return ResponseEntity.created(URI.create("/api/loans/" + loan.id())).body(loan);
    }

    @GetMapping("/{id}")
    public LoanResponse getLoan(@PathVariable Long id) {
        return loanService.getLoan(id);
    }

    @PostMapping("/{id}/fund")
    public LoanResponse fund(@PathVariable Long id, @Valid @RequestBody FundLoanRequest request) {
        return loanService.fund(id, request);
    }

    @PostMapping("/{id}/repayments")
    public LoanResponse repay(@PathVariable Long id, @Valid @RequestBody MoneyRequest request) {
        return loanService.repay(id, request.amount());
    }
}
