package com.practice.issuetracker.config;

import com.practice.issuetracker.exception.UnauthenticatedException;
import com.practice.issuetracker.model.User;
import com.practice.issuetracker.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Identifies the caller from the {@code X-User-Id} header (set by the API gateway) and exposes the
 * {@link User} to controllers as the request attribute {@value #CURRENT_USER}.
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    public static final String CURRENT_USER = "currentUser";

    // Servlet header lookup is case-insensitive, so this matches "X-User-Id" as well.
    private static final String USER_ID_HEADER = "x-user-id";

    private final UserRepository userRepository;

    public AuthInterceptor(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String rawUserId = request.getHeader(USER_ID_HEADER);
        if (rawUserId == null || rawUserId.isBlank()) {
            throw new UnauthenticatedException("Missing X-User-Id header");
        }

        Long userId;
        try {
            userId = Long.valueOf(rawUserId.trim());
        } catch (NumberFormatException e) {
            throw new UnauthenticatedException("Invalid X-User-Id header");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UnauthenticatedException("Unknown user " + userId));
        request.setAttribute(CURRENT_USER, user);
        return true;
    }
}
