package com.bankcore.dto.account;

import com.bankcore.enums.AccountType;
import jakarta.validation.constraints.NotNull;

public record CreateAccountRequest(

    @NotNull(message = "Account type is required")
    AccountType accountType

) {
}
