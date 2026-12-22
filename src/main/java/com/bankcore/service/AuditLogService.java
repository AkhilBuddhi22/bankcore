package com.bankcore.service;

import com.bankcore.dto.audit.AuditLogResponse;
import com.bankcore.entity.AuditLog;
import com.bankcore.enums.Role;
import com.bankcore.repository.AuditLogRepository;
import com.bankcore.repository.UserRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;
    private final UserRepository userRepository;

    public AuditLogService(
            AuditLogRepository auditLogRepository,
            UserRepository userRepository) {

        this.auditLogRepository = auditLogRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public Page<AuditLogResponse> getAuditLogs(
            String email,
            Long userId,
            String action,
            int page,
            int size) {

        userRepository.findByEmail(email)
                .filter(user -> user.isEnabled())
                .filter(user -> user.getRole() == Role.ADMIN)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Administrator access required"
                ));

        if (page < 0 || size < 1 || size > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid pagination parameters"
            );
        }

        if (userId != null && userId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid user ID"
            );
        }

        if (action != null &&
                (action.isBlank() || action.length() > 100)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid audit action"
            );
        }

        if (userId != null && action != null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Use one filter at a time"
            );
        }

        Pageable pageable = PageRequest.of(page, size);

        Page<AuditLog> logs;

        if (userId != null) {
            logs = auditLogRepository
                    .findByUserIdOrderByCreatedAtDesc(
                            userId, pageable
                    );

        } else if (action != null) {
            logs = auditLogRepository
                    .findByActionOrderByCreatedAtDesc(
                            action, pageable
                    );

        } else {
            logs = auditLogRepository
                    .findAllByOrderByCreatedAtDesc(pageable);
        }

        return logs.map(this::toResponse);
    }

    private AuditLogResponse toResponse(AuditLog log) {

        return new AuditLogResponse(
                log.getId(),
                log.getUser() == null
                        ? null : log.getUser().getId(),
                log.getAction(),
                log.getDetails(),
                log.getCreatedAt()
        );
    }
}

