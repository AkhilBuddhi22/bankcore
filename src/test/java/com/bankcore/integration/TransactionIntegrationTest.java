package com.bankcore.integration;

import com.bankcore.entity.User;
import com.bankcore.entity.Account;

import com.bankcore.enums.Role;
import com.bankcore.enums.AccountType;
import com.bankcore.enums.AccountStatus;
import com.bankcore.enums.TransactionStatus;

import com.bankcore.repository.UserRepository;
import com.bankcore.repository.AccountRepository;
import com.bankcore.repository.TransactionRepository;
import com.bankcore.repository.AuditLogRepository;

import com.bankcore.service.TransactionService;

import com.bankcore.dto.transaction.DepositRequest;
import com.bankcore.dto.transaction.WithdrawalRequest;
import com.bankcore.dto.transaction.TransferRequest;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class TransactionIntegrationTest {

    @Autowired
    private TransactionService transactionService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void verifyTestDatabase() {

        String database = jdbcTemplate.queryForObject(
                "SELECT current_database()",
                String.class
        );

        assertThat(database).isEqualTo("bankcore_test");
    }

    private User createCustomer() {

        User user = new User();

        user.setFullName("Integration Test Customer");

        user.setEmail(
                UUID.randomUUID() + "@bankcore.example");

        user.setPasswordHash("integration-test-placeholder");

        user.setRole(Role.CUSTOMER);
        user.setEnabled(true);

        return userRepository.saveAndFlush(user);
    }

    private Account createAccount(User user) {

        Account account = new Account();

        account.setUser(user);

        String accountNumber;

        do {
            accountNumber = "91" +
                    String.format("%010d",
                        java.util.concurrent.ThreadLocalRandom
                            .current()
                            .nextLong(10000000000L));

        } while (accountRepository
                .existsByAccountNumber(accountNumber));

        account.setAccountNumber(accountNumber);
        account.setAccountType(AccountType.SAVINGS);
        account.setStatus(AccountStatus.ACTIVE);
        account.setBalance(new BigDecimal("0.00"));

        return accountRepository.saveAndFlush(account);
    }

    private BigDecimal getBalance(Long accountId) {

        return jdbcTemplate.queryForObject(
                "SELECT balance FROM accounts WHERE id = ?",
                BigDecimal.class,
                accountId
        );
    }

    private String newKey() {
        return UUID.randomUUID().toString();
    }

    private void fundAccount(User user,
                             Account account,
                             String amount) {

        transactionService.deposit(
                user.getEmail(),
                new DepositRequest(
                        account.getId(),
                        new BigDecimal(amount),
                        "Integration test funding"
                ),
                newKey()
        );
    }

    @Test
    void depositPersistsBalanceAndTransaction() {

        User user = createCustomer();
        Account account = createAccount(user);

        var result = transactionService.deposit(
                user.getEmail(),
                new DepositRequest(
                        account.getId(),
                        new BigDecimal("1000.00"),
                        "Real deposit test"
                ),
                newKey()
        );

        assertThat(result.status())
                .isEqualTo(TransactionStatus.SUCCESS);

        assertThat(getBalance(account.getId()))
                .isEqualByComparingTo("1000.00");

        assertThat(transactionRepository
                .findByReferenceNumber(result.referenceNumber()))
                .isPresent();
    }

    @Test
    void withdrawalPersistsUpdatedBalance() {

        User user = createCustomer();
        Account account = createAccount(user);

        fundAccount(user, account, "1000.00");

        var result = transactionService.withdraw(
                user.getEmail(),
                new WithdrawalRequest(
                        account.getId(),
                        new BigDecimal("300.00"),
                        "Real withdrawal test"
                ),
                newKey()
        );

        assertThat(result.status())
                .isEqualTo(TransactionStatus.SUCCESS);

        assertThat(getBalance(account.getId()))
                .isEqualByComparingTo("700.00");

        assertThat(transactionRepository
                .findByReferenceNumber(result.referenceNumber()))
                .isPresent();
    }

    @Test
    void insufficientBalanceDoesNotModifyDatabase() {

        User user = createCustomer();
        Account account = createAccount(user);

        fundAccount(user, account, "500.00");

        long transactionCount =
                transactionRepository.count();

        assertThatThrownBy(() ->
                transactionService.withdraw(
                        user.getEmail(),
                        new WithdrawalRequest(
                                account.getId(),
                                new BigDecimal("800.00"),
                                "Insufficient balance test"
                        ),
                        newKey()
                ))
                .isInstanceOfSatisfying(
                        ResponseStatusException.class,
                        exception -> assertThat(
                            exception.getStatusCode().value()
                        ).isEqualTo(409)
                );

        assertThat(getBalance(account.getId()))
                .isEqualByComparingTo("500.00");

        assertThat(transactionRepository.count())
                .isEqualTo(transactionCount);
    }

    @Test
    void transferPersistsBothAccountBalances() {

        User sender = createCustomer();
        User recipient = createCustomer();

        Account source = createAccount(sender);
        Account target = createAccount(recipient);

        fundAccount(sender, source, "1000.00");

        var result = transactionService.transfer(
                sender.getEmail(),
                new TransferRequest(
                        source.getId(),
                        target.getAccountNumber(),
                        new BigDecimal("400.00"),
                        "Real transfer test"
                ),
                newKey()
        );

        assertThat(result.status())
                .isEqualTo(TransactionStatus.SUCCESS);

        assertThat(getBalance(source.getId()))
                .isEqualByComparingTo("600.00");

        assertThat(getBalance(target.getId()))
                .isEqualByComparingTo("400.00");

        BigDecimal total =
                getBalance(source.getId())
                    .add(getBalance(target.getId()));

        assertThat(total)
                .isEqualByComparingTo("1000.00");

        assertThat(transactionRepository
                .findByReferenceNumber(result.referenceNumber()))
                .isPresent();
    }

    @Test
    void failedTransferPreservesBothBalances() {

        User sender = createCustomer();
        User recipient = createCustomer();

        Account source = createAccount(sender);
        Account target = createAccount(recipient);

        fundAccount(sender, source, "1000.00");

        BigDecimal maximumBalance =
                new BigDecimal("99999999999999999.99");

        jdbcTemplate.update(
                "UPDATE accounts SET balance = ? WHERE id = ?",
                maximumBalance,
                target.getId()
        );

        long transactionCount =
                transactionRepository.count();

        long auditCount =
                auditLogRepository.count();

        assertThatThrownBy(() ->
                transactionService.transfer(
                        sender.getEmail(),
                        new TransferRequest(
                                source.getId(),
                                target.getAccountNumber(),
                                new BigDecimal("100.00"),
                                "Rollback verification"
                        ),
                        newKey()
                ))
                .isInstanceOfSatisfying(
                        ResponseStatusException.class,
                        exception -> assertThat(
                            exception.getStatusCode().value()
                        ).isEqualTo(409)
                );

        assertThat(getBalance(source.getId()))
                .isEqualByComparingTo("1000.00");

        assertThat(getBalance(target.getId()))
                .isEqualByComparingTo(maximumBalance);

        assertThat(transactionRepository.count())
                .isEqualTo(transactionCount);

        assertThat(auditLogRepository.count())
                .isEqualTo(auditCount);
    }


    @Test
    void concurrentWithdrawalsPreventDoubleSpending()
            throws Exception {

        User user = createCustomer();
        Account account = createAccount(user);

        fundAccount(user, account, "1000.00");

        var executor =
                java.util.concurrent.Executors
                    .newFixedThreadPool(2);

        var start =
                new java.util.concurrent.CountDownLatch(1);

        java.util.concurrent.Callable<Integer> withdrawal =
                () -> {

            start.await();

            try {

                transactionService.withdraw(
                        user.getEmail(),
                        new WithdrawalRequest(
                                account.getId(),
                                new BigDecimal("800.00"),
                                "Concurrent withdrawal"
                        ),
                        newKey()
                );

                return 201;

            } catch (ResponseStatusException exception) {

                return exception.getStatusCode().value();
            }
        };

        try {

            var first = executor.submit(withdrawal);
            var second = executor.submit(withdrawal);

            start.countDown();

            int firstStatus = first.get(
                    30,
                    java.util.concurrent.TimeUnit.SECONDS
            );

            int secondStatus = second.get(
                    30,
                    java.util.concurrent.TimeUnit.SECONDS
            );

            assertThat(java.util.List.of(
                    firstStatus, secondStatus))
                    .containsExactlyInAnyOrder(201, 409);

            assertThat(getBalance(account.getId()))
                    .isEqualByComparingTo("200.00");

            Long transactionCount =
                    jdbcTemplate.queryForObject(
                        """
                        SELECT COUNT(*)
                        FROM transactions
                        WHERE source_account_id = ?
                        OR target_account_id = ?
                        """,
                        Long.class,
                        account.getId(),
                        account.getId()
                    );

            assertThat(transactionCount).isEqualTo(2L);

        } finally {

            executor.shutdownNow();
        }
    }

    @Test
    void concurrentIdenticalRequestsCreateOnlyOneTransaction()
            throws Exception {

        User user = createCustomer();
        Account account = createAccount(user);

        String key = newKey();

        var executor =
                java.util.concurrent.Executors
                    .newFixedThreadPool(2);

        var start =
                new java.util.concurrent.CountDownLatch(1);

        java.util.concurrent.Callable<String> deposit =
                () -> {

            start.await();

            var result = transactionService.deposit(
                    user.getEmail(),
                    new DepositRequest(
                            account.getId(),
                            new BigDecimal("750.00"),
                            "Concurrent idempotency test"
                    ),
                    key
            );

            return result.referenceNumber();
        };

        try {

            var first = executor.submit(deposit);
            var second = executor.submit(deposit);

            start.countDown();

            String firstReference = first.get(
                    30,
                    java.util.concurrent.TimeUnit.SECONDS
            );

            String secondReference = second.get(
                    30,
                    java.util.concurrent.TimeUnit.SECONDS
            );

            assertThat(firstReference)
                    .isNotBlank()
                    .isEqualTo(secondReference);

            assertThat(getBalance(account.getId()))
                    .isEqualByComparingTo("750.00");

            Long transactionCount =
                    jdbcTemplate.queryForObject(
                        """
                        SELECT COUNT(*)
                        FROM transactions
                        WHERE target_account_id = ?
                        """,
                        Long.class,
                        account.getId()
                    );

            assertThat(transactionCount).isEqualTo(1L);

        } finally {

            executor.shutdownNow();
        }
    }


    @Test
    void databaseRejectsNegativeAccountBalance() {

        User user = createCustomer();
        Account account = createAccount(user);

        fundAccount(user, account, "500.00");

        assertThatThrownBy(() ->
                jdbcTemplate.update(
                        "UPDATE accounts SET balance = ? WHERE id = ?",
                        new BigDecimal("-100.00"),
                        account.getId()
                ))
                .isInstanceOf(
                    org.springframework.dao
                        .DataIntegrityViolationException.class
                );

        assertThat(getBalance(account.getId()))
                .isEqualByComparingTo("500.00");
    }

    @Test
    void databaseRejectsDuplicateAccountNumber() {

        User user = createCustomer();

        Account first = createAccount(user);
        Account second = createAccount(user);

        assertThatThrownBy(() ->
                jdbcTemplate.update(
                        "UPDATE accounts SET account_number = ? WHERE id = ?",
                        first.getAccountNumber(),
                        second.getId()
                ))
                .isInstanceOf(
                    org.springframework.dao
                        .DataIntegrityViolationException.class
                );

        String persistedNumber =
                jdbcTemplate.queryForObject(
                        "SELECT account_number FROM accounts WHERE id = ?",
                        String.class,
                        second.getId()
                );

        assertThat(persistedNumber)
                .isEqualTo(second.getAccountNumber());
    }

    @Test
    void databaseRejectsDuplicateCustomerEmail() {

        User first = createCustomer();
        User second = createCustomer();

        assertThatThrownBy(() ->
                jdbcTemplate.update(
                        "UPDATE users SET email = ? WHERE id = ?",
                        first.getEmail(),
                        second.getId()
                ))
                .isInstanceOf(
                    org.springframework.dao
                        .DataIntegrityViolationException.class
                );

        String persistedEmail =
                jdbcTemplate.queryForObject(
                        "SELECT email FROM users WHERE id = ?",
                        String.class,
                        second.getId()
                );

        assertThat(persistedEmail)
                .isEqualTo(second.getEmail());
    }

    @Test
    void successfulDepositCreatesPersistentAuditLog() {

        User user = createCustomer();
        Account account = createAccount(user);

        var result = transactionService.deposit(
                user.getEmail(),
                new DepositRequest(
                        account.getId(),
                        new BigDecimal("500.00"),
                        "Audit persistence test"
                ),
                newKey()
        );

        Long auditCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM audit_logs
                WHERE user_id = ?
                AND action = 'DEPOSIT_SUCCESS'
                AND details LIKE ?
                """,
                Long.class,
                user.getId(),
                "%" + result.referenceNumber() + "%"
        );

        assertThat(auditCount).isEqualTo(1L);
    }

    @Test
    void idempotentReplayDoesNotDuplicateAuditLog() {

        User user = createCustomer();
        Account account = createAccount(user);

        String key = newKey();

        DepositRequest request = new DepositRequest(
                account.getId(),
                new BigDecimal("500.00"),
                "Audit idempotency test"
        );

        var first = transactionService.deposit(
                user.getEmail(), request, key);

        var second = transactionService.deposit(
                user.getEmail(), request, key);

        assertThat(first.referenceNumber())
                .isEqualTo(second.referenceNumber());

        Long auditCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM audit_logs
                WHERE user_id = ?
                AND action = 'DEPOSIT_SUCCESS'
                """,
                Long.class,
                user.getId()
        );

        assertThat(auditCount).isEqualTo(1L);

        assertThat(getBalance(account.getId()))
                .isEqualByComparingTo("500.00");
    }

    private BigDecimal calculateLedgerBalance(Long accountId) {

        return jdbcTemplate.queryForObject(
                """
                SELECT
                    COALESCE(SUM(
                        CASE
                            WHEN target_account_id = ?
                            THEN amount
                            ELSE 0
                        END
                    ), 0)
                    -
                    COALESCE(SUM(
                        CASE
                            WHEN source_account_id = ?
                            THEN amount
                            ELSE 0
                        END
                    ), 0)
                FROM transactions
                WHERE status = 'SUCCESS'
                """,
                BigDecimal.class,
                accountId,
                accountId
        );
    }

    @Test
    void accountBalancesMatchTransactionLedger() {

        User sender = createCustomer();
        User recipient = createCustomer();

        Account source = createAccount(sender);
        Account target = createAccount(recipient);

        fundAccount(sender, source, "1000.00");
        fundAccount(recipient, target, "200.00");

        transactionService.withdraw(
                sender.getEmail(),
                new WithdrawalRequest(
                        source.getId(),
                        new BigDecimal("150.00"),
                        "Ledger withdrawal"
                ),
                newKey()
        );

        transactionService.transfer(
                sender.getEmail(),
                new TransferRequest(
                        source.getId(),
                        target.getAccountNumber(),
                        new BigDecimal("300.00"),
                        "Ledger transfer"
                ),
                newKey()
        );

        assertThat(getBalance(source.getId()))
                .isEqualByComparingTo("550.00");

        assertThat(getBalance(target.getId()))
                .isEqualByComparingTo("500.00");

        assertThat(getBalance(source.getId()))
                .isEqualByComparingTo(
                        calculateLedgerBalance(source.getId())
                );

        assertThat(getBalance(target.getId()))
                .isEqualByComparingTo(
                        calculateLedgerBalance(target.getId())
                );

        assertThat(getBalance(source.getId())
                .add(getBalance(target.getId())))
                .isEqualByComparingTo("1050.00");
    }
}
