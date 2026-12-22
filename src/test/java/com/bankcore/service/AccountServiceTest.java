package com.bankcore.service;

import com.bankcore.dto.account.AccountResponse;
import com.bankcore.dto.account.BalanceResponse;
import com.bankcore.dto.account.CreateAccountRequest;
import com.bankcore.entity.Account;
import com.bankcore.entity.User;
import com.bankcore.entity.AuditLog;
import com.bankcore.enums.AccountType;
import com.bankcore.enums.AccountStatus;
import com.bankcore.enums.Role;
import com.bankcore.repository.AccountRepository;
import com.bankcore.repository.UserRepository;
import com.bankcore.repository.AuditLogRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private AuditLogRepository auditLogRepository;

    @Mock
    private AccountNumberGenerator accountNumberGenerator;

    private AccountService accountService;

    private User customer;

    private static final String EMAIL =
            "customer@bankcore.example";

    private static final String ACCOUNT_NUMBER =
            "910000000001";

    @BeforeEach
    void setUp() {

        accountService = new AccountService(
                accountRepository,
                userRepository,
                auditLogRepository,
                accountNumberGenerator
        );

        customer = createUser(1L, EMAIL, true);
    }

    private User createUser(
            Long id,
            String email,
            boolean enabled) {

        User user = new User();

        ReflectionTestUtils.setField(user, "id", id);

        user.setFullName("Test Customer");
        user.setEmail(email);
        user.setPasswordHash("mock-password-hash");
        user.setRole(Role.CUSTOMER);
        user.setEnabled(enabled);

        return user;
    }

    private Account createAccount(
            Long id,
            User owner,
            String balance) {

        Account account = new Account();

        ReflectionTestUtils.setField(account, "id", id);

        account.setUser(owner);
        account.setAccountNumber(ACCOUNT_NUMBER);
        account.setAccountType(AccountType.SAVINGS);
        account.setStatus(AccountStatus.ACTIVE);
        account.setBalance(new BigDecimal(balance));

        return account;
    }

    private CreateAccountRequest request() {

        return new CreateAccountRequest(
                AccountType.SAVINGS
        );
    }

    private void mockCurrentCustomer() {

        when(userRepository.findByEmail(EMAIL))
                .thenReturn(Optional.of(customer));
    }

    private void mockSuccessfulCreation() {

        mockCurrentCustomer();

        when(accountNumberGenerator.generate())
                .thenReturn(ACCOUNT_NUMBER);

        when(accountRepository.saveAndFlush(any(Account.class)))
                .thenAnswer(invocation -> {

                    Account account = invocation.getArgument(0);

                    ReflectionTestUtils.setField(
                            account, "id", 10L
                    );

                    return account;
                });
    }

    private void assertStatus(
            Runnable operation,
            HttpStatus expected) {

        assertThatThrownBy(operation::run)
                .isInstanceOfSatisfying(
                        ResponseStatusException.class,
                        ex -> assertThat(ex.getStatusCode())
                                .isEqualTo(expected)
                );
    }

    @Test
    void createsAccountSuccessfully() {

        mockSuccessfulCreation();

        AccountResponse response =
                accountService.createAccount(EMAIL, request());

        assertThat(response.id()).isEqualTo(10L);

        assertThat(response.accountNumber())
                .isEqualTo(ACCOUNT_NUMBER);

        assertThat(response.accountType())
                .isEqualTo(AccountType.SAVINGS);

        assertThat(response.currency())
                .isEqualTo("INR");

        ArgumentCaptor<Account> captor =
                ArgumentCaptor.forClass(Account.class);

        verify(accountRepository)
                .saveAndFlush(captor.capture());

        assertThat(captor.getValue().getUser())
                .isSameAs(customer);
    }

    @Test
    void newAccountStartsWithZeroBalance() {

        mockSuccessfulCreation();

        AccountResponse response =
                accountService.createAccount(EMAIL, request());

        assertThat(response.balance())
                .isEqualByComparingTo("0.00");
    }

    @Test
    void newAccountHasActiveStatus() {

        mockSuccessfulCreation();

        AccountResponse response =
                accountService.createAccount(EMAIL, request());

        assertThat(response.status())
                .isEqualTo(AccountStatus.ACTIVE);
    }

    @Test
    void accountCreationProducesAuditLog() {

        mockSuccessfulCreation();

        accountService.createAccount(EMAIL, request());

        ArgumentCaptor<AuditLog> captor =
                ArgumentCaptor.forClass(AuditLog.class);

        verify(auditLogRepository)
                .save(captor.capture());

        AuditLog audit = captor.getValue();

        assertThat(audit.getAction())
                .isEqualTo("ACCOUNT_CREATED");

        assertThat(audit.getUser())
                .isSameAs(customer);

        assertThat(audit.getDetails())
                .contains("10");
    }

    @Test
    void nonexistentCustomerCannotCreateAccount() {

        when(userRepository.findByEmail(EMAIL))
                .thenReturn(Optional.empty());

        assertStatus(
                () -> accountService.createAccount(
                        EMAIL, request()),
                HttpStatus.UNAUTHORIZED
        );

        verifyNoInteractions(
                accountRepository,
                accountNumberGenerator,
                auditLogRepository
        );
    }

    @Test
    void disabledCustomerCannotCreateAccount() {

        customer.setEnabled(false);

        mockCurrentCustomer();

        assertStatus(
                () -> accountService.createAccount(
                        EMAIL, request()),
                HttpStatus.UNAUTHORIZED
        );

        verifyNoInteractions(
                accountRepository,
                accountNumberGenerator,
                auditLogRepository
        );
    }

    @Test
    void databaseConflictPreventsAccountCreation() {

        mockCurrentCustomer();

        when(accountNumberGenerator.generate())
                .thenReturn(ACCOUNT_NUMBER);

        when(accountRepository.saveAndFlush(any(Account.class)))
                .thenThrow(new DataIntegrityViolationException(
                        "Simulated database conflict"
                ));

        assertStatus(
                () -> accountService.createAccount(
                        EMAIL, request()),
                HttpStatus.CONFLICT
        );

        verifyNoInteractions(auditLogRepository);
    }

    @Test
    void retrievesAccountsForCurrentCustomer() {

        mockCurrentCustomer();

        Account first =
                createAccount(10L, customer, "500.00");

        Account second =
                createAccount(11L, customer, "1000.00");

        second.setAccountNumber("910000000002");

        when(accountRepository.findByUserId(1L))
                .thenReturn(List.of(first, second));

        List<AccountResponse> accounts =
                accountService.getAccounts(EMAIL);

        assertThat(accounts).hasSize(2);

        assertThat(accounts)
                .extracting(AccountResponse::id)
                .containsExactly(10L, 11L);

        verify(accountRepository).findByUserId(1L);
    }

    @Test
    void customerCanRetrieveOwnedAccount() {

        mockCurrentCustomer();

        Account account =
                createAccount(10L, customer, "750.00");

        when(accountRepository.findById(10L))
                .thenReturn(Optional.of(account));

        AccountResponse response =
                accountService.getAccount(EMAIL, 10L);

        assertThat(response.id()).isEqualTo(10L);

        assertThat(response.balance())
                .isEqualByComparingTo("750.00");
    }

    @Test
    void customerCannotRetrieveAnotherCustomersAccount() {

        mockCurrentCustomer();

        User otherCustomer = createUser(
                2L,
                "other@bankcore.example",
                true
        );

        Account account =
                createAccount(20L, otherCustomer, "500.00");

        when(accountRepository.findById(20L))
                .thenReturn(Optional.of(account));

        assertStatus(
                () -> accountService.getAccount(EMAIL, 20L),
                HttpStatus.NOT_FOUND
        );
    }

    @Test
    void nonexistentAccountReturnsNotFound() {

        mockCurrentCustomer();

        when(accountRepository.findById(999L))
                .thenReturn(Optional.empty());

        assertStatus(
                () -> accountService.getAccount(EMAIL, 999L),
                HttpStatus.NOT_FOUND
        );
    }

    @Test
    void customerCanRetrieveOwnBalance() {

        mockCurrentCustomer();

        Account account =
                createAccount(10L, customer, "1250.50");

        when(accountRepository.findById(10L))
                .thenReturn(Optional.of(account));

        BalanceResponse response =
                accountService.getBalance(EMAIL, 10L);

        assertThat(response.balance())
                .isEqualByComparingTo("1250.50");

        assertThat(response.currency())
                .isEqualTo("INR");

        assertThat(response.status())
                .isEqualTo(AccountStatus.ACTIVE);
    }

    @Test
    void customerCannotRetrieveAnotherCustomersBalance() {

        mockCurrentCustomer();

        User otherCustomer = createUser(
                2L,
                "other@bankcore.example",
                true
        );

        Account account =
                createAccount(20L, otherCustomer, "900.00");

        when(accountRepository.findById(20L))
                .thenReturn(Optional.of(account));

        assertStatus(
                () -> accountService.getBalance(EMAIL, 20L),
                HttpStatus.NOT_FOUND
        );
    }

    @Test
    void duplicateAccountNumberTriggersRetry() {

        mockCurrentCustomer();

        String duplicateNumber = "910000000001";
        String uniqueNumber = "910000000002";

        when(accountNumberGenerator.generate())
                .thenReturn(duplicateNumber, uniqueNumber);

        when(accountRepository.existsByAccountNumber(
                duplicateNumber))
                .thenReturn(true);

        when(accountRepository.existsByAccountNumber(
                uniqueNumber))
                .thenReturn(false);

        when(accountRepository.saveAndFlush(any(Account.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0));

        AccountResponse response =
                accountService.createAccount(EMAIL, request());

        assertThat(response.accountNumber())
                .isEqualTo(uniqueNumber);

        verify(accountNumberGenerator, times(2))
                .generate();
    }

    @Test
    void accountNumberGenerationFailsAfterTenAttempts() {

        mockCurrentCustomer();

        when(accountNumberGenerator.generate())
                .thenReturn(ACCOUNT_NUMBER);

        when(accountRepository.existsByAccountNumber(
                ACCOUNT_NUMBER))
                .thenReturn(true);

        assertStatus(
                () -> accountService.createAccount(
                        EMAIL, request()),
                HttpStatus.SERVICE_UNAVAILABLE
        );

        verify(accountNumberGenerator, times(10))
                .generate();

        verify(accountRepository, times(10))
                .existsByAccountNumber(ACCOUNT_NUMBER);

        verify(accountRepository, never())
                .saveAndFlush(any(Account.class));

        verifyNoInteractions(auditLogRepository);
    }
}
