package com.bankcore.dto.transaction;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record WithdrawalRequest(

    @NotNull(message = "Account ID is required")
    @Positive(message = "Account ID must be positive")
    Long accountId,

    @NotNull(message = "Amount is required")
    @DecimalMin(value = "0.01", message = "Minimum amount is 0.01")
    @DecimalMax(value = "10000000.00", message = "Maximum amount exceeded")
    @Digits(integer = 8, fraction = 2)
    BigDecimal amount,

    @Size(max = 255)
    String description

) {
}
