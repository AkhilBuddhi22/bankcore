package com.bankcore.dto.account;

import com.bankcore.enums.AccountStatus;
import java.math.BigDecimal;

public record BalanceResponse(

    Long accountId,
    String accountNumber,
    BigDecimal balance,
    String currency,
    AccountStatus status

) {
}
