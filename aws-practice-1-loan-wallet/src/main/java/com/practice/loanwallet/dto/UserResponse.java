package com.practice.loanwallet.dto;

import com.practice.loanwallet.model.User;

import java.math.BigDecimal;

public record UserResponse(Long id, String name, BigDecimal balance) {

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getName(), user.getBalance());
    }
}
