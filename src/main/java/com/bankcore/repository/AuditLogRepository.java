package com.bankcore.repository;

import com.bankcore.entity.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface AuditLogRepository
        extends JpaRepository<AuditLog, Long> {

    Page<AuditLog> findByUserIdOrderByCreatedAtDesc(
        Long userId,
        Pageable pageable
    );

    Page<AuditLog> findByActionOrderByCreatedAtDesc(
        String action,
        Pageable pageable
    );

    Page<AuditLog> findAllByOrderByCreatedAtDesc(
        Pageable pageable
    );
}
