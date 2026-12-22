package com.bankcore.service;

import com.bankcore.dto.account.AccountResponse;
import com.bankcore.dto.account.BalanceResponse;
import com.bankcore.dto.account.CreateAccountRequest;
import com.bankcore.entity.Account;
import com.bankcore.entity.User;
import com.bankcore.entity.AuditLog;
import com.bankcore.enums.AccountStatus;
import com.bankcore.repository.AccountRepository;
import com.bankcore.repository.UserRepository;
import com.bankcore.repository.AuditLogRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.util.List;

@Service
public class AccountService {

    private static final String CURRENCY = "INR";

    private final AccountRepository accountRepository;
    private final UserRepository userRepository;
    private final AuditLogRepository auditLogRepository;
    private final AccountNumberGenerator accountNumberGenerator;

    public AccountService(
            AccountRepository accountRepository,
            UserRepository userRepository,
            AuditLogRepository auditLogRepository,
            AccountNumberGenerator accountNumberGenerator) {

        this.accountRepository = accountRepository;
        this.userRepository = userRepository;
        this.auditLogRepository = auditLogRepository;
        this.accountNumberGenerator = accountNumberGenerator;
    }

    @Transactional
    public AccountResponse createAccount(
            String email,
            CreateAccountRequest request) {

        User user = getCurrentUser(email);

        Account account = new Account();

        account.setUser(user);
        account.setAccountNumber(generateUniqueAccountNumber());
        account.setAccountType(request.accountType());
        account.setStatus(AccountStatus.ACTIVE);
        account.setBalance(new BigDecimal("0.00"));

        Account savedAccount;

        try {
            savedAccount = accountRepository.saveAndFlush(account);
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Unable to create account. Please retry."
            );
        }

        auditLogRepository.save(
                new AuditLog(
                        user,
                        "ACCOUNT_CREATED",
                        "Created account ID: " + savedAccount.getId()
                )
        );

        return toAccountResponse(savedAccount);
    }

    @Transactional(readOnly = true)
    public List<AccountResponse> getAccounts(String email) {

        User user = getCurrentUser(email);

        return accountRepository.findByUserId(user.getId())
                .stream()
                .map(this::toAccountResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public AccountResponse getAccount(
            String email,
            Long accountId) {

        Account account = getOwnedAccount(email, accountId);

        return toAccountResponse(account);
    }

    @Transactional(readOnly = true)
    public BalanceResponse getBalance(
            String email,
            Long accountId) {

        Account account = getOwnedAccount(email, accountId);

        return new BalanceResponse(
                account.getId(),
                account.getAccountNumber(),
                account.getBalance(),
                CURRENCY,
                account.getStatus()
        );
    }

    private User getCurrentUser(String email) {

        return userRepository.findByEmail(email)
                .filter(User::isEnabled)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "User unavailable"
                ));
    }

    private Account getOwnedAccount(
            String email,
            Long accountId) {

        User user = getCurrentUser(email);

        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Account not found"
                ));

        if (!account.getUser().getId().equals(user.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Account not found"
            );
        }

        return account;
    }

    private String generateUniqueAccountNumber() {

        for (int attempt = 0; attempt < 10; attempt++) {

            String accountNumber = accountNumberGenerator.generate();

            if (!accountRepository.existsByAccountNumber(accountNumber)) {
                return accountNumber;
            }
        }

        throw new ResponseStatusException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "Unable to generate account number"
        );
    }

    private AccountResponse toAccountResponse(Account account) {

        return new AccountResponse(
                account.getId(),
                account.getAccountNumber(),
                account.getAccountType(),
                account.getStatus(),
                account.getBalance(),
                CURRENCY,
                account.getCreatedAt(),
                account.getUpdatedAt()
        );
    }
}
