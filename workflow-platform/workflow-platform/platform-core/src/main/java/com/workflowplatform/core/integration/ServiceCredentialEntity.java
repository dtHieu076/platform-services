package com.workflowplatform.core.integration;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

/** UC-34. Never store the raw secret â€” only secret_hash (bcrypt). */
@Getter
@Setter
@Entity
@Table(name = "service_credentials")
public class ServiceCredentialEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "service_id", nullable = false)
    private UUID serviceId;

    @Column(name = "credential_type", nullable = false, length = 50)
    private String credentialType; // api_key / oauth2_client

    @Column(name = "client_id", nullable = false)
    private String clientId;

    @Column(name = "secret_hash", nullable = false)
    private String secretHash; // bcrypt, rounds=12

    @Column(name = "status", nullable = false, length = 50)
    private String status = "active"; // active/revoked

    @Column(name = "expires_at")
    private Instant expiresAt;

    @Column(name = "issued_at", nullable = false)
    private Instant issuedAt;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    @Column(name = "revoked_by")
    private UUID revokedBy;
}
