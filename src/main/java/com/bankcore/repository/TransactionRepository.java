package com.bankcore.repository;

import com.bankcore.entity.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;

public interface TransactionRepository
        extends JpaRepository<Transaction, Long> {

    Optional<Transaction> findByReferenceNumber(
        String referenceNumber
    );

    Optional<Transaction> findByInitiatedByIdAndIdempotencyKey(
        Long userId,
        String idempotencyKey
    );

    @Query("""
        SELECT t FROM Transaction t
        WHERE t.sourceAccount.id = :accountId
           OR t.targetAccount.id = :accountId
        ORDER BY t.createdAt DESC, t.id DESC
        """)
    Page<Transaction> findAccountTransactions(
        @Param("accountId") Long accountId,
        Pageable pageable
    );
}
