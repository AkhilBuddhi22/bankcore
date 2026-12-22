package com.bankcore.service;

import com.bankcore.dto.transaction.*;
import com.bankcore.entity.Account;
import com.bankcore.entity.User;
import com.bankcore.entity.Transaction;
import com.bankcore.entity.AuditLog;
import com.bankcore.enums.AccountStatus;
import com.bankcore.enums.TransactionType;
import com.bankcore.enums.TransactionStatus;
import com.bankcore.enums.Role;
import com.bankcore.repository.*;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;
import java.util.Optional;

@Service
public class TransactionService {

    private static final String CURRENCY = "INR";

    private static final BigDecimal MAX_BALANCE =
            new BigDecimal("99999999999999999.99");

    private final AccountRepository accountRepository;
    private final UserRepository userRepository;
    private final TransactionRepository transactionRepository;
    private final AuditLogRepository auditLogRepository;

    public TransactionService(
            AccountRepository accountRepository,
            UserRepository userRepository,
            TransactionRepository transactionRepository,
            AuditLogRepository auditLogRepository) {

        this.accountRepository = accountRepository;
        this.userRepository = userRepository;
        this.transactionRepository = transactionRepository;
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional
    public TransactionResponse deposit(
            String email,
            DepositRequest request,
            String idempotencyKey) {

        User user = getCurrentUserForUpdate(email);
        validateKey(idempotencyKey);

        BigDecimal amount = validateAmount(request.amount());

        Account account = lockAccount(request.accountId());

        verifyOwnership(account, user);

        var existing = findExisting(
                user, idempotencyKey,
                TransactionType.DEPOSIT,
                null, account.getId(),
                amount, request.description()
        );

        if (existing.isPresent()) {
            return toResponse(existing.get());
        }

        verifyActive(account);
        credit(account, amount);

        return recordTransaction(
                user,
                null,
                account,
                amount,
                TransactionType.DEPOSIT,
                idempotencyKey,
                request.description()
        );
    }

    @Transactional
    public TransactionResponse withdraw(
            String email,
            WithdrawalRequest request,
            String idempotencyKey) {

        User user = getCurrentUserForUpdate(email);
        validateKey(idempotencyKey);

        BigDecimal amount = validateAmount(request.amount());

        Account account = lockAccount(request.accountId());

        verifyOwnership(account, user);

        var existing = findExisting(
                user, idempotencyKey,
                TransactionType.WITHDRAWAL,
                account.getId(), null,
                amount, request.description()
        );

        if (existing.isPresent()) {
            return toResponse(existing.get());
        }

        verifyActive(account);
        debit(account, amount);

        return recordTransaction(
                user,
                account,
                null,
                amount,
                TransactionType.WITHDRAWAL,
                idempotencyKey,
                request.description()
        );
    }

    @Transactional
    public TransactionResponse transfer(
            String email,
            TransferRequest request,
            String idempotencyKey) {

        User user = getCurrentUserForUpdate(email);
        validateKey(idempotencyKey);

        BigDecimal amount = validateAmount(request.amount());

        Long sourceId = request.sourceAccountId();

        Long targetId = accountRepository
                .findIdByAccountNumber(request.targetAccountNumber())
                
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Target account not found"
                ));

        if (sourceId.equals(targetId)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Cannot transfer to the same account"
            );
        }

        // Acquire locks in ascending ID order.
        Account first = lockAccount(Math.min(sourceId, targetId));
        Account second = lockAccount(Math.max(sourceId, targetId));

        Account source = first.getId().equals(sourceId)
                ? first : second;

        Account target = first.getId().equals(targetId)
                ? first : second;

        verifyOwnership(source, user);

        var existing = findExisting(
                user, idempotencyKey,
                TransactionType.TRANSFER,
                sourceId, targetId,
                amount, request.description()
        );

        if (existing.isPresent()) {
            return toResponse(existing.get());
        }

        verifyActive(source);
        verifyActive(target);

        debit(source, amount);
        credit(target, amount);

        return recordTransaction(
                user,
                source,
                target,
                amount,
                TransactionType.TRANSFER,
                idempotencyKey,
                request.description()
        );
    }

    @Transactional(readOnly = true)
    public Page<TransactionResponse> getHistory(
            String email,
            Long accountId,
            int page,
            int size) {

        User user = getCurrentUser(email);

        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Account not found"
                ));

        verifyOwnership(account, user);

        if (page < 0 || size < 1 || size > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid pagination parameters"
            );
        }

        return transactionRepository.findAccountTransactions(
                accountId,
                PageRequest.of(page, size)
        ).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public TransactionResponse getTransaction(
            String email,
            String referenceNumber) {

        User user = getCurrentUser(email);

        Transaction transaction = transactionRepository
                .findByReferenceNumber(referenceNumber)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Transaction not found"
                ));

        boolean authorized =
                transaction.getInitiatedBy().getId().equals(user.getId())
                || isOwner(transaction.getSourceAccount(), user)
                || isOwner(transaction.getTargetAccount(), user);

        if (!authorized) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Transaction not found"
            );
        }

        return toResponse(transaction);
    }

    private TransactionResponse recordTransaction(
            User user,
            Account source,
            Account target,
            BigDecimal amount,
            TransactionType type,
            String idempotencyKey,
            String description) {

        Transaction transaction = new Transaction();

        transaction.setInitiatedBy(user);
        transaction.setSourceAccount(source);
        transaction.setTargetAccount(target);
        transaction.setAmount(amount);
        transaction.setType(type);
        transaction.setStatus(TransactionStatus.SUCCESS);
        transaction.setIdempotencyKey(idempotencyKey);
        transaction.setDescription(description);

        Transaction saved =
                transactionRepository.saveAndFlush(transaction);

        auditLogRepository.save(
                new AuditLog(
                        user,
                        type.name() + "_SUCCESS",
                        "Transaction reference: "
                                + saved.getReferenceNumber()
                )
        );

        return toResponse(saved);
    }

    private Optional<Transaction> findExisting(
            User user,
            String key,
            TransactionType type,
            Long sourceId,
            Long targetId,
            BigDecimal amount,
            String description) {

        var existing = transactionRepository
                .findByInitiatedByIdAndIdempotencyKey(
                        user.getId(), key
                );

        if (existing.isPresent()) {

            Transaction transaction = existing.get();

            boolean matches =
                    transaction.getType() == type
                    && Objects.equals(
                            accountId(transaction.getSourceAccount()),
                            sourceId)
                    && Objects.equals(
                            accountId(transaction.getTargetAccount()),
                            targetId)
                    && transaction.getAmount().compareTo(amount) == 0
                    && Objects.equals(
                            transaction.getDescription(), description);

            if (!matches) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Idempotency key already used for another request"
                );
            }
        }

        return existing;
    }

    private User getCurrentUserForUpdate(String email) {

        return userRepository.findByEmailForUpdate(email)
                .filter(User::isEnabled)
                .filter(user -> user.getRole() == Role.CUSTOMER)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Customer unavailable"
                ));
    }

    private User getCurrentUser(String email) {

        return userRepository.findByEmail(email)
                .filter(User::isEnabled)
                .filter(user -> user.getRole() == Role.CUSTOMER)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Customer unavailable"
                ));
    }

    private Account lockAccount(Long accountId) {

        return accountRepository.findByIdForUpdate(accountId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Account not found"
                ));
    }

    private boolean isOwner(Account account, User user) {

        return account != null
                && account.getUser().getId().equals(user.getId());
    }

    private void verifyOwnership(Account account, User user) {

        if (!isOwner(account, user)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Account not found"
            );
        }
    }

    private void verifyActive(Account account) {

        if (account.getStatus() != AccountStatus.ACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Account is not active"
            );
        }
    }

    private void debit(Account account, BigDecimal amount) {

        if (account.getBalance().compareTo(amount) < 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Insufficient balance"
            );
        }

        account.setBalance(account.getBalance().subtract(amount));
    }

    private void credit(Account account, BigDecimal amount) {

        BigDecimal updatedBalance =
                account.getBalance().add(amount);

        if (updatedBalance.compareTo(MAX_BALANCE) > 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Maximum account balance exceeded"
            );
        }

        account.setBalance(updatedBalance);
    }

    private BigDecimal validateAmount(BigDecimal amount) {

        if (amount == null
                || amount.compareTo(new BigDecimal("0.01")) < 0
                || amount.compareTo(new BigDecimal("10000000.00")) > 0
                || amount.scale() > 2) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid transaction amount"
            );
        }

        return amount.setScale(2, RoundingMode.UNNECESSARY);
    }

    private void validateKey(String key) {

        if (key == null || key.isBlank() || key.length() > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Valid Idempotency-Key header is required"
            );
        }
    }

    private Long accountId(Account account) {
        return account == null ? null : account.getId();
    }

    private String accountNumber(Account account) {
        return account == null ? null : account.getAccountNumber();
    }

    private TransactionResponse toResponse(Transaction transaction) {

        return new TransactionResponse(
                transaction.getReferenceNumber(),
                transaction.getType(),
                transaction.getStatus(),
                accountNumber(transaction.getSourceAccount()),
                accountNumber(transaction.getTargetAccount()),
                transaction.getAmount(),
                CURRENCY,
                transaction.getDescription(),
                transaction.getCreatedAt()
        );
    }
}
