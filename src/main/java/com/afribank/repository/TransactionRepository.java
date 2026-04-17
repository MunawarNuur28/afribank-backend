package com.afribank.repository;

import com.afribank.model.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.UUID;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, UUID> {
    boolean existsByIdempotencyKey(UUID idempotencyKey);
    List<Transaction> findBySenderBuidOrderByCreatedAtDesc(UUID senderBuid);
}