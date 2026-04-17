package com.afribank.repository;

import com.afribank.model.DeviceKey;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface DeviceKeyRepository extends JpaRepository<DeviceKey, UUID> {
    Optional<DeviceKey> findByBuid(UUID buid);
}