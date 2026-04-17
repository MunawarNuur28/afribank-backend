package com.afribank.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "handles")
public class Handle {

    @Id
    @Column(length = 30)
    private String handle;

    @Column(nullable = false, columnDefinition = "uuid")
    private UUID buid;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public String getHandle() { return handle; }
    public void setHandle(String handle) { this.handle = handle; }
    public UUID getBuid() { return buid; }
    public void setBuid(UUID buid) { this.buid = buid; }
}
