package com.bankcore.controller;

import com.bankcore.dto.transaction.*;
import com.bankcore.service.TransactionService;

import jakarta.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@PreAuthorize("hasRole('CUSTOMER')")
public class TransactionController {

    private final TransactionService transactionService;

    public TransactionController(
            TransactionService transactionService) {

        this.transactionService = transactionService;
    }

    @PostMapping("/transactions/deposit")
    public ResponseEntity<TransactionResponse> deposit(
            @AuthenticationPrincipal Jwt jwt,
            @RequestHeader("Idempotency-Key") String key,
            @Valid @RequestBody DepositRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(transactionService.deposit(
                        jwt.getSubject(), request, key
                ));
    }

    @PostMapping("/transactions/withdraw")
    public ResponseEntity<TransactionResponse> withdraw(
            @AuthenticationPrincipal Jwt jwt,
            @RequestHeader("Idempotency-Key") String key,
            @Valid @RequestBody WithdrawalRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(transactionService.withdraw(
                        jwt.getSubject(), request, key
                ));
    }

    @PostMapping("/transactions/transfer")
    public ResponseEntity<TransactionResponse> transfer(
            @AuthenticationPrincipal Jwt jwt,
            @RequestHeader("Idempotency-Key") String key,
            @Valid @RequestBody TransferRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(transactionService.transfer(
                        jwt.getSubject(), request, key
                ));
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
