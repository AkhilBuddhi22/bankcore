package com.bankcore.dto.transaction;

import com.bankcore.enums.TransactionType;
import com.bankcore.enums.TransactionStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record TransactionResponse(

    String referenceNumber,
    TransactionType type,
    TransactionStatus status,
    String sourceAccountNumber,
    String targetAccountNumber,
    BigDecimal amount,
    String currency,
    String description,
    Instant createdAt

) {
}
