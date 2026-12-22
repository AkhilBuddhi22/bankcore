package com.bankcore.service;

import com.bankcore.dto.transaction.DepositRequest;
import com.bankcore.entity.Account;
import com.bankcore.entity.User;
import com.bankcore.entity.Transaction;
import com.bankcore.enums.*;
import com.bankcore.repository.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private AuditLogRepository auditLogRepository;

    @Test
    void depositIncreasesBalance() {

        TransactionService service = new TransactionService(
                accountRepository,
                userRepository,
                transactionRepository,
                auditLogRepository
        );

        User user = new User();

        ReflectionTestUtils.setField(user, "id", 1L);

        user.setEmail("test@bankcore.example");
        user.setRole(Role.CUSTOMER);
        user.setEnabled(true);

        Account account = new Account();

        ReflectionTestUtils.setField(account, "id", 10L);

        account.setUser(user);
        account.setAccountNumber("910000000001");
        account.setAccountType(AccountType.SAVINGS);
        account.setStatus(AccountStatus.ACTIVE);
        account.setBalance(new BigDecimal("1000.00"));

        when(userRepository.findByEmailForUpdate(
                "test@bankcore.example"))
                .thenReturn(Optional.of(user));

        when(accountRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.of(account));

        when(transactionRepository.saveAndFlush(
                any(Transaction.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0));

        DepositRequest request = new DepositRequest(
                10L,
                new BigDecimal("250.00"),
                "Test deposit"
        );

        var response = service.deposit(
                "test@bankcore.example",
                request,
                "test-key"
        );

        assertThat(account.getBalance())
                .isEqualByComparingTo("1250.00");

        assertThat(response.status())
                .isEqualTo(TransactionStatus.SUCCESS);

        assertThat(response.type())
                .isEqualTo(TransactionType.DEPOSIT);

        verify(auditLogRepository).save(any());
    }


    private TransactionService createService() {
        return new TransactionService(
                accountRepository,
                userRepository,
                transactionRepository,
                auditLogRepository
        );
    }

    private Account prepareAccount(boolean owned) {

        User user = new User();
        ReflectionTestUtils.setField(user, "id", 1L);
        user.setEmail("test@bankcore.example");
        user.setRole(Role.CUSTOMER);
        user.setEnabled(true);

        User owner = user;

        if (!owned) {
            owner = new User();
            ReflectionTestUtils.setField(owner, "id", 2L);
        }

        Account account = new Account();
        ReflectionTestUtils.setField(account, "id", 10L);
        account.setUser(owner);
        account.setAccountNumber("910000000001");
        account.setAccountType(AccountType.SAVINGS);
        account.setStatus(AccountStatus.ACTIVE);
        account.setBalance(new BigDecimal("1000.00"));

        when(userRepository.findByEmailForUpdate(
                "test@bankcore.example"))
                .thenReturn(Optional.of(user));

        when(accountRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.of(account));

        return account;
    }

    private void mockCustomer() {

        User user = new User();
        ReflectionTestUtils.setField(user, "id", 1L);
        user.setRole(Role.CUSTOMER);
        user.setEnabled(true);

        when(userRepository.findByEmailForUpdate(
                "test@bankcore.example"))
                .thenReturn(Optional.of(user));
    }

    private void assertStatus(
            Runnable operation,
            int expectedStatus) {

        assertThatThrownBy(operation::run)
                .isInstanceOfSatisfying(
                    org.springframework.web.server.ResponseStatusException.class,
                    ex -> assertThat(ex.getStatusCode().value())
                            .isEqualTo(expectedStatus)
                );
    }

    @Test
    void withdrawalDecreasesBalance() {

        Account account = prepareAccount(true);

        when(transactionRepository.saveAndFlush(
                any(Transaction.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0));

        var request =
                new com.bankcore.dto.transaction.WithdrawalRequest(
                        10L,
                        new BigDecimal("250.00"),
                        "Test withdrawal"
                );

        var response = createService().withdraw(
                "test@bankcore.example",
                request,
                "withdraw-key"
        );

        assertThat(account.getBalance())
                .isEqualByComparingTo("750.00");

        assertThat(response.status())
                .isEqualTo(TransactionStatus.SUCCESS);

        assertThat(response.type())
                .isEqualTo(TransactionType.WITHDRAWAL);

        verify(auditLogRepository).save(any());
    }

    @Test
    void insufficientBalancePreventsWithdrawal() {

        Account account = prepareAccount(true);

        var request =
                new com.bankcore.dto.transaction.WithdrawalRequest(
                        10L,
                        new BigDecimal("1500.00"),
                        "Excess withdrawal"
                );

        assertStatus(() -> createService().withdraw(
                "test@bankcore.example",
                request,
                "insufficient-key"
        ), 409);

        assertThat(account.getBalance())
                .isEqualByComparingTo("1000.00");

        verify(transactionRepository, never())
                .saveAndFlush(any());

        verifyNoInteractions(auditLogRepository);
    }

    @Test
    void negativeDepositIsRejected() {

        mockCustomer();

        var request = new DepositRequest(
                10L,
                new BigDecimal("-100.00"),
                "Invalid deposit"
        );

        assertStatus(() -> createService().deposit(
                "test@bankcore.example",
                request,
                "negative-key"
        ), 400);

        verifyNoInteractions(
                accountRepository,
                transactionRepository,
                auditLogRepository
        );
    }

    @Test
    void zeroDepositIsRejected() {

        mockCustomer();

        var request = new DepositRequest(
                10L,
                new BigDecimal("0.00"),
                "Invalid deposit"
        );

        assertStatus(() -> createService().deposit(
                "test@bankcore.example",
                request,
                "zero-key"
        ), 400);

        verifyNoInteractions(
                accountRepository,
                transactionRepository,
                auditLogRepository
        );
    }

    @Test
    void cannotDepositIntoAnotherCustomersAccount() {

        Account account = prepareAccount(false);

        var request = new DepositRequest(
                10L,
                new BigDecimal("250.00"),
                "Unauthorized deposit"
        );

        assertStatus(() -> createService().deposit(
                "test@bankcore.example",
                request,
                "ownership-key"
        ), 404);

        assertThat(account.getBalance())
                .isEqualByComparingTo("1000.00");

        verifyNoInteractions(
                transactionRepository,
                auditLogRepository
        );
    }



    @Test
    void excessiveDecimalPrecisionIsRejected() {

        mockCustomer();

        var request = new DepositRequest(
                10L,
                new BigDecimal("100.999"),
                "Invalid precision"
        );

        assertStatus(() -> createService().deposit(
                "test@bankcore.example",
                request,
                "precision-key"
        ), 400);

        verifyNoInteractions(
                accountRepository,
                transactionRepository,
                auditLogRepository
        );
    }

    @Test
    void excessiveTransactionAmountIsRejected() {

        mockCustomer();

        var request = new DepositRequest(
                10L,
                new BigDecimal("10000001.00"),
                "Excess amount"
        );

        assertStatus(() -> createService().deposit(
                "test@bankcore.example",
                request,
                "maximum-key"
        ), 400);

        verifyNoInteractions(
                accountRepository,
                transactionRepository,
                auditLogRepository
        );
    }

    @Test
    void maximumAccountBalanceCannotBeExceeded() {

        Account account = prepareAccount(true);

        account.setBalance(
                new BigDecimal("99999999999999999.99")
        );

        var request = new DepositRequest(
                10L,
                new BigDecimal("1.00"),
                "Balance overflow"
        );

        assertStatus(() -> createService().deposit(
                "test@bankcore.example",
                request,
                "overflow-key"
        ), 409);

        assertThat(account.getBalance())
                .isEqualByComparingTo(
                        "99999999999999999.99");

        verify(transactionRepository, never())
                .saveAndFlush(any());

        verifyNoInteractions(auditLogRepository);
    }

    @Test
    void frozenAccountCannotReceiveDeposit() {

        Account account = prepareAccount(true);
        account.setStatus(AccountStatus.FROZEN);

        var request = new DepositRequest(
                10L,
                new BigDecimal("250.00"),
                "Frozen account"
        );

        assertStatus(() -> createService().deposit(
                "test@bankcore.example",
                request,
                "frozen-key"
        ), 409);

        assertThat(account.getBalance())
                .isEqualByComparingTo("1000.00");

        verify(transactionRepository, never())
                .saveAndFlush(any());

        verifyNoInteractions(auditLogRepository);
    }

    @Test
    void closedAccountCannotWithdraw() {

        Account account = prepareAccount(true);
        account.setStatus(AccountStatus.CLOSED);

        var request =
                new com.bankcore.dto.transaction.WithdrawalRequest(
                        10L,
                        new BigDecimal("250.00"),
                        "Closed account"
                );

        assertStatus(() -> createService().withdraw(
                "test@bankcore.example",
                request,
                "closed-key"
        ), 409);

        assertThat(account.getBalance())
                .isEqualByComparingTo("1000.00");

        verify(transactionRepository, never())
                .saveAndFlush(any());

        verifyNoInteractions(auditLogRepository);
    }

    @Test
    void missingIdempotencyKeyIsRejected() {

        mockCustomer();

        var request = new DepositRequest(
                10L,
                new BigDecimal("250.00"),
                "Missing key"
        );

        assertStatus(() -> createService().deposit(
                "test@bankcore.example",
                request,
                null
        ), 400);

        verifyNoInteractions(
                accountRepository,
                transactionRepository,
                auditLogRepository
        );
    }

    @Test
    void cannotWithdrawFromAnotherCustomersAccount() {

        Account account = prepareAccount(false);

        var request =
                new com.bankcore.dto.transaction.WithdrawalRequest(
                        10L,
                        new BigDecimal("250.00"),
                        "Unauthorized withdrawal"
                );

        assertStatus(() -> createService().withdraw(
                "test@bankcore.example",
                request,
                "unauthorized-key"
        ), 404);

        assertThat(account.getBalance())
                .isEqualByComparingTo("1000.00");

        verifyNoInteractions(
                transactionRepository,
                auditLogRepository
        );
    }



    private Account prepareTargetAccount() {

        User recipient = new User();
        ReflectionTestUtils.setField(recipient, "id", 2L);

        Account target = new Account();
        ReflectionTestUtils.setField(target, "id", 20L);

        target.setUser(recipient);
        target.setAccountNumber("910000000002");
        target.setAccountType(AccountType.SAVINGS);
        target.setStatus(AccountStatus.ACTIVE);
        target.setBalance(new BigDecimal("500.00"));

        when(accountRepository.findIdByAccountNumber(
                "910000000002"))
                .thenReturn(Optional.of(20L));

        when(accountRepository.findByIdForUpdate(20L))
                .thenReturn(Optional.of(target));

        return target;
    }

    @Test
    void transferUpdatesBothBalances() {

        Account source = prepareAccount(true);
        Account target = prepareTargetAccount();

        when(transactionRepository.saveAndFlush(
                any(Transaction.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0));

        var request =
                new com.bankcore.dto.transaction.TransferRequest(
                        10L,
                        "910000000002",
                        new BigDecimal("300.00"),
                        "Test transfer"
                );

        var response = createService().transfer(
                "test@bankcore.example",
                request,
                "transfer-key"
        );

        assertThat(source.getBalance())
                .isEqualByComparingTo("700.00");

        assertThat(target.getBalance())
                .isEqualByComparingTo("800.00");

        assertThat(source.getBalance().add(target.getBalance()))
                .isEqualByComparingTo("1500.00");

        assertThat(response.type())
                .isEqualTo(TransactionType.TRANSFER);

        assertThat(response.status())
                .isEqualTo(TransactionStatus.SUCCESS);

        verify(auditLogRepository).save(any());
    }

    @Test
    void cannotTransferFromAnotherCustomersAccount() {

        Account source = prepareAccount(false);
        Account target = prepareTargetAccount();

        var request =
                new com.bankcore.dto.transaction.TransferRequest(
                        10L,
                        "910000000002",
                        new BigDecimal("300.00"),
                        "Unauthorized transfer"
                );

        assertStatus(() -> createService().transfer(
                "test@bankcore.example",
                request,
                "unauthorized-transfer"
        ), 404);

        assertThat(source.getBalance())
                .isEqualByComparingTo("1000.00");

        assertThat(target.getBalance())
                .isEqualByComparingTo("500.00");

        verifyNoInteractions(
                transactionRepository,
                auditLogRepository
        );
    }

    @Test
    void cannotTransferToSameAccount() {

        mockCustomer();

        when(accountRepository.findIdByAccountNumber(
                "910000000001"))
                .thenReturn(Optional.of(10L));

        var request =
                new com.bankcore.dto.transaction.TransferRequest(
                        10L,
                        "910000000001",
                        new BigDecimal("100.00"),
                        "Self transfer"
                );

        assertStatus(() -> createService().transfer(
                "test@bankcore.example",
                request,
                "self-transfer"
        ), 400);

        verify(accountRepository, never())
                .findByIdForUpdate(anyLong());

        verifyNoInteractions(
                transactionRepository,
                auditLogRepository
        );
    }

    @Test
    void nonexistentRecipientIsRejected() {

        mockCustomer();

        when(accountRepository.findIdByAccountNumber(
                "000000000000"))
                .thenReturn(Optional.empty());

        var request =
                new com.bankcore.dto.transaction.TransferRequest(
                        10L,
                        "000000000000",
                        new BigDecimal("100.00"),
                        "Missing recipient"
                );

        assertStatus(() -> createService().transfer(
                "test@bankcore.example",
                request,
                "missing-recipient"
        ), 404);

        verify(accountRepository, never())
                .findByIdForUpdate(anyLong());

        verifyNoInteractions(
                transactionRepository,
                auditLogRepository
        );
    }

    private Transaction existingDeposit(Account account) {

        Transaction transaction = new Transaction();

        transaction.setInitiatedBy(account.getUser());
        transaction.setTargetAccount(account);
        transaction.setAmount(new BigDecimal("250.00"));
        transaction.setType(TransactionType.DEPOSIT);
        transaction.setStatus(TransactionStatus.SUCCESS);
        transaction.setIdempotencyKey("replay-key");
        transaction.setDescription("Test deposit");

        ReflectionTestUtils.setField(
                transaction,
                "referenceNumber",
                "11111111-1111-4111-8111-111111111111"
        );

        return transaction;
    }

    @Test
    void identicalRequestReturnsExistingTransaction() {

        Account account = prepareAccount(true);

        Transaction existing = existingDeposit(account);

        when(transactionRepository
                .findByInitiatedByIdAndIdempotencyKey(
                        1L, "replay-key"))
                .thenReturn(Optional.of(existing));

        var request = new DepositRequest(
                10L,
                new BigDecimal("250.00"),
                "Test deposit"
        );

        var response = createService().deposit(
                "test@bankcore.example",
                request,
                "replay-key"
        );

        assertThat(response.referenceNumber())
                .isEqualTo(existing.getReferenceNumber());

        assertThat(account.getBalance())
                .isEqualByComparingTo("1000.00");

        verify(transactionRepository, never())
                .saveAndFlush(any());

        verifyNoInteractions(auditLogRepository);
    }

    @Test
    void sameKeyWithDifferentAmountIsRejected() {

        Account account = prepareAccount(true);

        Transaction existing = existingDeposit(account);

        when(transactionRepository
                .findByInitiatedByIdAndIdempotencyKey(
                        1L, "replay-key"))
                .thenReturn(Optional.of(existing));

        var request = new DepositRequest(
                10L,
                new BigDecimal("500.00"),
                "Test deposit"
        );

        assertStatus(() -> createService().deposit(
                "test@bankcore.example",
                request,
                "replay-key"
        ), 409);

        assertThat(account.getBalance())
                .isEqualByComparingTo("1000.00");

        verify(transactionRepository, never())
                .saveAndFlush(any());

        verifyNoInteractions(auditLogRepository);
    }



    @Test
    void successfulTransactionCreatesAuditLog() {

        Account account = prepareAccount(true);

        when(transactionRepository.saveAndFlush(
                any(Transaction.class)))
                .thenAnswer(invocation -> {

                    Transaction transaction =
                            invocation.getArgument(0);

                    ReflectionTestUtils.setField(
                            transaction,
                            "referenceNumber",
                            "audit-test-reference"
                    );

                    return transaction;
                });

        var request = new DepositRequest(
                10L,
                new BigDecimal("250.00"),
                "Audit verification"
        );

        createService().deposit(
                "test@bankcore.example",
                request,
                "audit-key"
        );

        var captor =
                org.mockito.ArgumentCaptor.forClass(
                        com.bankcore.entity.AuditLog.class
                );

        verify(auditLogRepository).save(captor.capture());

        var audit = captor.getValue();

        assertThat(audit.getAction())
                .isEqualTo("DEPOSIT_SUCCESS");

        assertThat(audit.getUser().getId())
                .isEqualTo(1L);

        assertThat(audit.getDetails())
                .contains("audit-test-reference");

        assertThat(account.getBalance())
                .isEqualByComparingTo("1250.00");
    }

    @Test
    void transferLocksAccountsInAscendingIdOrder() {

        mockCustomer();

        User owner = new User();
        ReflectionTestUtils.setField(owner, "id", 1L);

        Account source = new Account();
        ReflectionTestUtils.setField(source, "id", 30L);

        source.setUser(owner);
        source.setAccountNumber("910000000003");
        source.setAccountType(AccountType.SAVINGS);
        source.setStatus(AccountStatus.ACTIVE);
        source.setBalance(new BigDecimal("1000.00"));

        Account target = prepareTargetAccount();

        when(accountRepository.findByIdForUpdate(30L))
                .thenReturn(Optional.of(source));

        when(transactionRepository.saveAndFlush(
                any(Transaction.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0));

        var request =
                new com.bankcore.dto.transaction.TransferRequest(
                        30L,
                        "910000000002",
                        new BigDecimal("100.00"),
                        "Lock order verification"
                );

        createService().transfer(
                "test@bankcore.example",
                request,
                "lock-order-key"
        );

        var order = inOrder(
                userRepository,
                accountRepository
        );

        order.verify(userRepository)
                .findByEmailForUpdate(
                        "test@bankcore.example");

        order.verify(accountRepository)
                .findIdByAccountNumber("910000000002");

        order.verify(accountRepository)
                .findByIdForUpdate(20L);

        order.verify(accountRepository)
                .findByIdForUpdate(30L);

        assertThat(source.getBalance())
                .isEqualByComparingTo("900.00");

        assertThat(target.getBalance())
                .isEqualByComparingTo("600.00");
    }

    private User mockReadCustomer() {

        User user = new User();
        ReflectionTestUtils.setField(user, "id", 1L);

        user.setEmail("test@bankcore.example");
        user.setRole(Role.CUSTOMER);
        user.setEnabled(true);

        when(userRepository.findByEmail(
                "test@bankcore.example"))
                .thenReturn(Optional.of(user));

        return user;
    }

    private Account createReadAccount(User owner) {

        Account account = new Account();
        ReflectionTestUtils.setField(account, "id", 10L);

        account.setUser(owner);
        account.setAccountNumber("910000000001");
        account.setAccountType(AccountType.SAVINGS);
        account.setStatus(AccountStatus.ACTIVE);
        account.setBalance(new BigDecimal("1000.00"));

        return account;
    }

    @Test
    void customerCanRetrieveOwnTransactionHistory() {

        User user = mockReadCustomer();

        Account account = createReadAccount(user);

        when(accountRepository.findById(10L))
                .thenReturn(Optional.of(account));

        Transaction transaction = existingDeposit(account);

        var pageable =
                org.springframework.data.domain.PageRequest.of(
                        0, 20);

        var page =
                new org.springframework.data.domain.PageImpl<>(
                        java.util.List.of(transaction),
                        pageable,
                        1
                );

        when(transactionRepository.findAccountTransactions(
                10L, pageable))
                .thenReturn(page);

        var result = createService().getHistory(
                "test@bankcore.example",
                10L,
                0,
                20
        );

        assertThat(result.getTotalElements())
                .isEqualTo(1);

        assertThat(result.getContent().get(0)
                .referenceNumber())
                .isEqualTo(transaction.getReferenceNumber());

        assertThat(result.getContent().get(0).amount())
                .isEqualByComparingTo("250.00");
    }

    @Test
    void customerCannotReadAnotherAccountsHistory() {

        mockReadCustomer();

        User other = new User();
        ReflectionTestUtils.setField(other, "id", 2L);

        Account account = createReadAccount(other);

        when(accountRepository.findById(10L))
                .thenReturn(Optional.of(account));

        assertStatus(() -> createService().getHistory(
                "test@bankcore.example",
                10L,
                0,
                20
        ), 404);

        verifyNoInteractions(transactionRepository);
    }

    @Test
    void invalidPaginationIsRejected() {

        User user = mockReadCustomer();

        Account account = createReadAccount(user);

        when(accountRepository.findById(10L))
                .thenReturn(Optional.of(account));

        assertStatus(() -> createService().getHistory(
                "test@bankcore.example",
                10L,
                0,
                101
        ), 400);

        verifyNoInteractions(transactionRepository);
    }

    @Test
    void unrelatedCustomerCannotReadTransaction() {

        mockReadCustomer();

        User other = new User();
        ReflectionTestUtils.setField(other, "id", 2L);

        Account account = createReadAccount(other);

        Transaction transaction = existingDeposit(account);

        when(transactionRepository.findByReferenceNumber(
                transaction.getReferenceNumber()))
                .thenReturn(Optional.of(transaction));

        assertStatus(() -> createService().getTransaction(
                "test@bankcore.example",
                transaction.getReferenceNumber()
        ), 404);
    }

}
