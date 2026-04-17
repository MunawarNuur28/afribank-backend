package com.afribank.repository;

import com.afribank.model.BankIdentity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.UUID;

@Repository
public interface IdentityRepository extends JpaRepository<BankIdentity, UUID> {}