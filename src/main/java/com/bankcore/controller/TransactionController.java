package com.bankcore.controller;

import com.bankcore.dto.transaction.*;
import com.bankcore.service.TransactionService;
import com.bankcore.service.TransactionAuditService;

import jakarta.validation.Valid;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.function.Supplier;

@RestController
@RequestMapping("/api")
@PreAuthorize("hasRole('CUSTOMER')")
public class TransactionController {

    private static final Logger log =
            LoggerFactory.getLogger(TransactionController.class);

    private final TransactionService transactionService;
    private final TransactionAuditService transactionAuditService;

    public TransactionController(
            TransactionService transactionService,
            TransactionAuditService transactionAuditService) {

        this.transactionService = transactionService;
        this.transactionAuditService = transactionAuditService;
    }

    @PostMapping("/transactions/deposit")
    public ResponseEntity<TransactionResponse> deposit(
            @AuthenticationPrincipal Jwt jwt,
            @RequestHeader("Idempotency-Key") String key,
            @Valid @RequestBody DepositRequest request) {

        return executeTransaction(
                jwt.getSubject(),
                "DEPOSIT",
                () -> transactionService.deposit(
                        jwt.getSubject(), request, key
                )
        );
    }

    @PostMapping("/transactions/withdraw")
    public ResponseEntity<TransactionResponse> withdraw(
            @AuthenticationPrincipal Jwt jwt,
            @RequestHeader("Idempotency-Key") String key,
            @Valid @RequestBody WithdrawalRequest request) {

        return executeTransaction(
                jwt.getSubject(),
                "WITHDRAWAL",
                () -> transactionService.withdraw(
                        jwt.getSubject(), request, key
                )
        );
    }

    @PostMapping("/transactions/transfer")
    public ResponseEntity<TransactionResponse> transfer(
            @AuthenticationPrincipal Jwt jwt,
            @RequestHeader("Idempotency-Key") String key,
            @Valid @RequestBody TransferRequest request) {

        return executeTransaction(
                jwt.getSubject(),
                "TRANSFER",
                () -> transactionService.transfer(
                        jwt.getSubject(), request, key
                )
        );
    }

    private ResponseEntity<TransactionResponse> executeTransaction(
            String email,
            String operation,
            Supplier<TransactionResponse> transaction) {

        try {
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(transaction.get());

        } catch (ResponseStatusException ex) {

            try {
                transactionAuditService.recordFailure(
                        email,
                        operation,
                        ex.getStatusCode().value()
                );
            } catch (RuntimeException auditException) {
                log.error(
                        "Failed to persist transaction failure audit: {}",
                        operation
                );
            }

            throw ex;
        }
    }

    @GetMapping("/accounts/{id}/transactions")
    public ResponseEntity<Page<TransactionResponse>> history(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        return ResponseEntity.ok(
                transactionService.getHistory(
                        jwt.getSubject(), id, page, size
                )
        );
    }

    @GetMapping("/transactions/{reference}")
    public ResponseEntity<TransactionResponse> getTransaction(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String reference) {

        return ResponseEntity.ok(
                transactionService.getTransaction(
                        jwt.getSubject(), reference
                )
        );
    }
}
