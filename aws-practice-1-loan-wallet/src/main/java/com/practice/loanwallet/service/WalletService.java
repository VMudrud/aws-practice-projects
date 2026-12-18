package com.practice.loanwallet.service;

import com.practice.loanwallet.exception.BusinessRuleException;
import com.practice.loanwallet.model.User;
import com.practice.loanwallet.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

/**
 * Low-level wallet operations. Callers are responsible for checking that a debit is covered.
 */
@Service
public class WalletService {

    public static final BigDecimal MAX_BALANCE = new BigDecimal("50000.00");

    private final UserRepository userRepository;

    public WalletService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public void debit(User user, BigDecimal amount) {
        user.setBalance(user.getBalance().subtract(amount));
        userRepository.save(user);
    }

    public void credit(User user, BigDecimal amount) {
        BigDecimal newBalance = user.getBalance().add(amount);
        if (newBalance.compareTo(MAX_BALANCE) > 0) {
            throw new BusinessRuleException("WALLET_LIMIT_EXCEEDED",
                    "Wallet balance of user " + user.getId() + " cannot exceed " + MAX_BALANCE);
        }
        user.setBalance(newBalance);
        userRepository.save(user);
    }
}
