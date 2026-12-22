package com.bankcore.dto.account;

import com.bankcore.enums.AccountType;
import com.bankcore.enums.AccountStatus;
import java.math.BigDecimal;
import java.time.Instant;

public record AccountResponse(

    Long id,
    String accountNumber,
    AccountType accountType,
    AccountStatus status,
    BigDecimal balance,
    String currency,
    Instant createdAt,
    Instant updatedAt

) {
}
