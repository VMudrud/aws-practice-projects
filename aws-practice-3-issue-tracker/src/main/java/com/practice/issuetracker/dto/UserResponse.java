package com.practice.issuetracker.dto;

import com.practice.issuetracker.model.Role;
import com.practice.issuetracker.model.User;

public record UserResponse(Long id, String name, Role role) {

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getName(), user.getRole());
    }
}
