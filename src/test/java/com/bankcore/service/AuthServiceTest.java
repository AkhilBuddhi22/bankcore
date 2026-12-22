package com.bankcore.service;

import com.bankcore.dto.auth.AuthResponse;
import com.bankcore.dto.auth.LoginRequest;
import com.bankcore.dto.auth.RegisterRequest;
import com.bankcore.entity.User;
import com.bankcore.enums.Role;
import com.bankcore.repository.UserRepository;
import com.bankcore.security.JwtService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtService jwtService;

    private AuthService authService;

    private static final String EMAIL =
            "test@bankcore.example";

    private static final String PASSWORD =
            "TestPassword@123";

    private static final String ENCODED_PASSWORD =
            "mock-encoded-password";

    @BeforeEach
    void setUp() {

        authService = new AuthService(
                userRepository,
                passwordEncoder,
                authenticationManager,
                jwtService
        );
    }

    private RegisterRequest registrationRequest() {

        return new RegisterRequest(
                "Test Customer",
                EMAIL,
                PASSWORD
        );
    }

    private User createUser(boolean enabled) {

        User user = new User();

        user.setFullName("Test Customer");
        user.setEmail(EMAIL);
        user.setPasswordHash(ENCODED_PASSWORD);
        user.setRole(Role.CUSTOMER);
        user.setEnabled(enabled);

        return user;
    }

    private void mockSuccessfulRegistration() {

        when(passwordEncoder.encode(PASSWORD))
                .thenReturn(ENCODED_PASSWORD);

        when(userRepository.saveAndFlush(any(User.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0));

        when(jwtService.generateToken(any(User.class)))
                .thenReturn("mock-jwt-token");

        when(jwtService.getExpirationSeconds())
                .thenReturn(3600L);
    }

    @Test
    void registerSuccessfullyReturnsJwt() {

        mockSuccessfulRegistration();

        AuthResponse response =
                authService.register(registrationRequest());

        assertThat(response.accessToken())
                .isEqualTo("mock-jwt-token");

        assertThat(response.tokenType())
                .isEqualTo("Bearer");

        assertThat(response.email())
                .isEqualTo(EMAIL);

        verify(userRepository)
                .saveAndFlush(any(User.class));
    }

    @Test
    void duplicateEmailIsRejected() {

        when(userRepository.existsByEmail(EMAIL))
                .thenReturn(true);

        assertThatThrownBy(() ->
                authService.register(registrationRequest()))
                .isInstanceOfSatisfying(
                        ResponseStatusException.class,
                        ex -> assertThat(ex.getStatusCode())
                                .isEqualTo(HttpStatus.CONFLICT)
                );

        verify(userRepository, never())
                .saveAndFlush(any(User.class));

        verifyNoInteractions(passwordEncoder, jwtService);
    }

    @Test
    void registrationNormalizesEmailAndName() {

        mockSuccessfulRegistration();

        RegisterRequest request = new RegisterRequest(
                "  Test Customer  ",
                "  TEST@BANKCORE.EXAMPLE  ",
                PASSWORD
        );

        authService.register(request);

        ArgumentCaptor<User> captor =
                ArgumentCaptor.forClass(User.class);

        verify(userRepository)
                .saveAndFlush(captor.capture());

        assertThat(captor.getValue().getEmail())
                .isEqualTo(EMAIL);

        assertThat(captor.getValue().getFullName())
                .isEqualTo("Test Customer");

        verify(userRepository).existsByEmail(EMAIL);
    }

    @Test
    void registrationStoresEncodedPassword() {

        mockSuccessfulRegistration();

        authService.register(registrationRequest());

        ArgumentCaptor<User> captor =
                ArgumentCaptor.forClass(User.class);

        verify(userRepository)
                .saveAndFlush(captor.capture());

        assertThat(captor.getValue().getPasswordHash())
                .isEqualTo(ENCODED_PASSWORD)
                .isNotEqualTo(PASSWORD);

        verify(passwordEncoder).encode(PASSWORD);
    }

    @Test
    void registrationAssignsEnabledCustomerRole() {

        mockSuccessfulRegistration();

        AuthResponse response =
                authService.register(registrationRequest());

        ArgumentCaptor<User> captor =
                ArgumentCaptor.forClass(User.class);

        verify(userRepository)
                .saveAndFlush(captor.capture());

        assertThat(captor.getValue().getRole())
                .isEqualTo(Role.CUSTOMER);

        assertThat(captor.getValue().isEnabled())
                .isTrue();

        assertThat(response.role())
                .isEqualTo("CUSTOMER");
    }

    @Test
    void registrationRejectsOversizedPassword() {

        String oversizedPassword =
                "\u00E9".repeat(37);

        RegisterRequest request = new RegisterRequest(
                "Test Customer",
                EMAIL,
                oversizedPassword
        );

        assertThatThrownBy(() ->
                authService.register(request))
                .isInstanceOfSatisfying(
                        ResponseStatusException.class,
                        ex -> assertThat(ex.getStatusCode())
                                .isEqualTo(HttpStatus.BAD_REQUEST)
                );

        verifyNoInteractions(
                userRepository,
                passwordEncoder,
                jwtService
        );
    }

    @Test
    void registrationHandlesDatabaseConflict() {

        when(passwordEncoder.encode(PASSWORD))
                .thenReturn(ENCODED_PASSWORD);

        when(userRepository.saveAndFlush(any(User.class)))
                .thenThrow(new DataIntegrityViolationException(
                        "Simulated database conflict"
                ));

        assertThatThrownBy(() ->
                authService.register(registrationRequest()))
                .isInstanceOfSatisfying(
                        ResponseStatusException.class,
                        ex -> assertThat(ex.getStatusCode())
                                .isEqualTo(HttpStatus.CONFLICT)
                );

        verifyNoInteractions(jwtService);
    }

    @Test
    void loginSuccessfullyReturnsJwt() {

        User user = createUser(true);

        when(userRepository.findByEmail(EMAIL))
                .thenReturn(Optional.of(user));

        when(jwtService.generateToken(user))
                .thenReturn("mock-login-token");

        when(jwtService.getExpirationSeconds())
                .thenReturn(3600L);

        AuthResponse response = authService.login(
                new LoginRequest(
                        "  TEST@BANKCORE.EXAMPLE  ",
                        PASSWORD
                )
        );

        assertThat(response.accessToken())
                .isEqualTo("mock-login-token");

        assertThat(response.email())
                .isEqualTo(EMAIL);

        assertThat(response.role())
                .isEqualTo("CUSTOMER");

        ArgumentCaptor<UsernamePasswordAuthenticationToken>
                captor = ArgumentCaptor.forClass(
                        UsernamePasswordAuthenticationToken.class
                );

        verify(authenticationManager)
                .authenticate(captor.capture());

        assertThat(captor.getValue().getPrincipal())
                .isEqualTo(EMAIL);

        assertThat(captor.getValue().getCredentials())
                .isEqualTo(PASSWORD);
    }

    @Test
    void invalidCredentialsAreRejected() {

        when(authenticationManager.authenticate(any()))
                .thenThrow(new BadCredentialsException(
                        "Invalid credentials"
                ));

        assertThatThrownBy(() ->
                authService.login(
                        new LoginRequest(EMAIL, "wrong-password")
                ))
                .isInstanceOfSatisfying(
                        ResponseStatusException.class,
                        ex -> assertThat(ex.getStatusCode())
                                .isEqualTo(HttpStatus.UNAUTHORIZED)
                );

        verifyNoInteractions(userRepository, jwtService);
    }

    @Test
    void disabledUserCannotLogin() {

        when(userRepository.findByEmail(EMAIL))
                .thenReturn(Optional.of(createUser(false)));

        assertThatThrownBy(() ->
                authService.login(
                        new LoginRequest(EMAIL, PASSWORD)
                ))
                .isInstanceOfSatisfying(
                        ResponseStatusException.class,
                        ex -> assertThat(ex.getStatusCode())
                                .isEqualTo(HttpStatus.UNAUTHORIZED)
                );

        verifyNoInteractions(jwtService);
    }

    @Test
    void nonexistentUserCannotLogin() {

        when(userRepository.findByEmail(EMAIL))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() ->
                authService.login(
                        new LoginRequest(EMAIL, PASSWORD)
                ))
                .isInstanceOfSatisfying(
                        ResponseStatusException.class,
                        ex -> assertThat(ex.getStatusCode())
                                .isEqualTo(HttpStatus.UNAUTHORIZED)
                );

        verifyNoInteractions(jwtService);
    }

    @Test
    void loginRejectsOversizedPassword() {

        assertThatThrownBy(() ->
                authService.login(
                        new LoginRequest(
                                EMAIL,
                                "a".repeat(73)
                        )
                ))
                .isInstanceOfSatisfying(
                        ResponseStatusException.class,
                        ex -> assertThat(ex.getStatusCode())
                                .isEqualTo(HttpStatus.BAD_REQUEST)
                );

        verifyNoInteractions(
                authenticationManager,
                userRepository,
                jwtService
        );
    }
}
