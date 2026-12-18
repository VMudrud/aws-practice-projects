package com.practice.loanwallet.service;

import com.practice.loanwallet.dto.UserResponse;
import com.practice.loanwallet.exception.NotFoundException;
import com.practice.loanwallet.model.User;
import com.practice.loanwallet.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final WalletService walletService;

    public UserService(UserRepository userRepository, WalletService walletService) {
        this.userRepository = userRepository;
        this.walletService = walletService;
    }

    @Transactional(readOnly = true)
    public UserResponse getUser(Long id) {
        return UserResponse.from(requireUser(id));
    }

    @Transactional
    public UserResponse deposit(Long id, BigDecimal amount) {
        User user = requireUser(id);
        walletService.credit(user, amount);
        return UserResponse.from(user);
    }

    public User requireUser(Long id) {
        return userRepository.findById(id).orElseThrow(() -> NotFoundException.user(id));
    }
}
