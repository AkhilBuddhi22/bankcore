package com.bankcore.entity;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(
    name = "audit_logs",
    indexes = {
        @Index(name = "idx_audit_user",
               columnList = "user_id"),
        @Index(name = "idx_audit_action",
               columnList = "action"),
        @Index(name = "idx_audit_created",
               columnList = "created_at")
    }
)
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", updatable = false)
    private User user;

    @Column(nullable = false, length = 100,
            updatable = false)
    private String action;

    @Column(nullable = false, length = 1000,
            updatable = false)
    private String details;

    @Column(name = "created_at", nullable = false,
            updatable = false)
    private Instant createdAt;

    protected AuditLog() {
    }

    public AuditLog(User user, String action, String details) {
        this.user = user;
        this.action = action;
        this.details = details;
    }

    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public String getAction() {
        return action;
    }

    public String getDetails() {
        return details;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
