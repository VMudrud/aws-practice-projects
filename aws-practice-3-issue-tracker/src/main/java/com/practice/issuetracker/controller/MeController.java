package com.practice.issuetracker.controller;

import com.practice.issuetracker.config.AuthInterceptor;
import com.practice.issuetracker.dto.UserResponse;
import com.practice.issuetracker.model.User;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class MeController {

    @GetMapping("/api/me")
    public UserResponse me(@RequestAttribute(AuthInterceptor.CURRENT_USER) User currentUser) {
        return UserResponse.from(currentUser);
    }
}
