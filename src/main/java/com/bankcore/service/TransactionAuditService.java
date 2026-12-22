package com.bankcore.service;

import com.bankcore.entity.AuditLog;
import com.bankcore.entity.User;
import com.bankcore.repository.AuditLogRepository;
import com.bankcore.repository.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TransactionAuditService {

    private final AuditLogRepository auditLogRepository;
    private final UserRepository userRepository;

    public TransactionAuditService(
            AuditLogRepository auditLogRepository,
            UserRepository userRepository) {

        this.auditLogRepository = auditLogRepository;
        this.userRepository = userRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordFailure(
            String email,
            String operation,
            int statusCode) {

        User user = userRepository.findByEmail(email)
                .orElse(null);

        String action = operation + "_FAILED";

        String details =
                "Transaction rejected. HTTP status: " + statusCode;

        auditLogRepository.save(
                new AuditLog(user, action, details)
        );
    }
}
