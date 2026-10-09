package com.workflowplatform.core.integration.infrastructure.persistence.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import lombok.*;

@Entity
@Table(
    name = "service_credentials",
    indexes = {
      @Index(name = "idx_svc_cred_service_id", columnList = "service_id"),
      @Index(name = "idx_svc_cred_service_status", columnList = "service_id,status"),
      @Index(name = "idx_svc_cred_secret_ref", columnList = "secret_reference")
    })
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ServiceCredentialJpaEntity {

  @Id private UUID id;

  @Column(name = "service_id", nullable = false)
  private UUID serviceId;

  @Column(name = "credential_type", nullable = false, length = 50)
  private String credentialType;

  @Column(name = "label")
  private String label;

  @Column(name = "api_key_prefix", nullable = false, unique = true, length = 255)
  private String apiKeyPrefix;

  @Column(name = "secret_reference", nullable = false, length = 64)
  private String secretReference;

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
