package com.workflowplatform.core.integration.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "service_credentials")
public class ServiceCredentialJpaEntity {

    @Id
    private UUID id;

    @Column(name = "service_id", nullable = false)
    private UUID serviceId;

    @Column(name = "credential_type", nullable = false, length = 50)
    private String credentialType;

    @Column(name = "label")
    private String label;

    @Column(
            name = "api_key_prefix",
            nullable = false,
            unique = true,
            length = 255
    )
    private String apiKeyPrefix;

    @Column(name = "secret_hash", nullable = false, length = 255)
    private String secretHash;

    @Column(name = "status", nullable = false, length = 50)
    private String status;

    @Column(name = "issued_at", nullable = false)
    private Instant issuedAt;

    @Column(name = "expires_at")
    private Instant expiresAt;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    @Column(name = "issued_by")
    private UUID issuedBy;

    @Column(name = "revoked_by")
    private UUID revokedBy;
}