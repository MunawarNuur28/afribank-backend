package com.afribank.repository;

import com.afribank.model.Handle;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface HandleRepository extends JpaRepository<Handle, String> {
    Optional<Handle> findByHandle(String handle);
    boolean existsByHandle(String handle);
    Optional<Handle> findByBuid(UUID buid);
}
