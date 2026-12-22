package com.bankcore.dto.transaction;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record TransferRequest(

    @NotNull(message = "Source account ID is required")
    @Positive(message = "Source account ID must be positive")
    Long sourceAccountId,

    @NotBlank(message = "Target account number is required")
    @Pattern(
        regexp = "[0-9]{12}",
        message = "Target account number must contain 12 digits"
    )
    String targetAccountNumber,

    @NotNull(message = "Amount is required")
    @DecimalMin(value = "0.01", message = "Minimum amount is 0.01")
    @DecimalMax(value = "10000000.00", message = "Maximum amount exceeded")
    @Digits(integer = 8, fraction = 2)
    BigDecimal amount,

    @Size(max = 255)
    String description

) {
}
