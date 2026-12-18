package com.practice.loanwallet.controller;

import com.practice.loanwallet.dto.LoanResponse;
import com.practice.loanwallet.dto.MoneyRequest;
import com.practice.loanwallet.dto.UserResponse;
import com.practice.loanwallet.service.LoanService;
import com.practice.loanwallet.service.UserService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;
    private final LoanService loanService;

    public UserController(UserService userService, LoanService loanService) {
        this.userService = userService;
        this.loanService = loanService;
    }

    @GetMapping("/{id}")
    public UserResponse getUser(@PathVariable Long id) {
        return userService.getUser(id);
    }

    @PostMapping("/{id}/deposits")
    public UserResponse deposit(@PathVariable Long id, @Valid @RequestBody MoneyRequest request) {
        return userService.deposit(id, request.amount());
    }

    @GetMapping("/{id}/loans")
    public List<LoanResponse> getLoans(@PathVariable Long id) {
        return loanService.loansOfUser(id);
    }

    @GetMapping("/{id}/investments")
    public List<LoanResponse> getInvestments(@PathVariable Long id) {
        return loanService.investmentsOfUser(id);
    }
}
