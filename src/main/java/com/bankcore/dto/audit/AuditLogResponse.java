package com.bankcore.dto.audit;

import java.time.Instant;

public record AuditLogResponse(
        Long id,
        Long userId,
        String action,
        String details,
        Instant createdAt
) {
}
