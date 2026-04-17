package com.afribank.repository;

import com.afribank.model.Account;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AccountRepository extends JpaRepository<Account, UUID> {
    Optional<Account> findByBuidAndCurrency(UUID buid, String currency);
    List<Account> findByBuid(UUID buid);
}