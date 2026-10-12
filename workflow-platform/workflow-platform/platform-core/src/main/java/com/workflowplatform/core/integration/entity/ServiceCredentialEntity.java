package com.workflowplatform.core.integration.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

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
public class ServiceCredentialEntity {

  private static final String CREDENTIAL_TYPE_API_KEY = "api_key";
  private static final String STATUS_ACTIVE = "active";
  private static final String STATUS_REVOKED = "revoked";
  private static final int API_KEY_PREFIX_MIN = 4;
  private static final int API_KEY_PREFIX_MAX = 32;
  private static final int SECRET_REFERENCE_MAX = 64;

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

  @Column(name = "last_used_at")
  private Instant lastUsedAt;

  @Column(name = "last_used_ip", length = 64)
  private String lastUsedIp;

  /** Ghi nhận credential vừa được dùng — gọi bởi flush worker. */
  public void markUsed(Instant at, String ip) {
    this.lastUsedAt = at;
    this.lastUsedIp = ip;
  }

  // ============================================================
  // FACTORY
  // ============================================================

  public static ServiceCredentialEntity issueApiKey(
      UUID serviceId,
      String label,
      String prefix,
      String secretReference,
      Instant expiresAt,
      UUID issuedBy,
      Instant now) {

    Objects.requireNonNull(serviceId, "serviceId");
    Objects.requireNonNull(prefix, "apiKeyPrefix");
    Objects.requireNonNull(secretReference, "secretReference");
    Objects.requireNonNull(now, "now");

    validateApiKeyPrefix(prefix);
    validateSecretReference(secretReference);

    ServiceCredentialEntity entity = new ServiceCredentialEntity();
    entity.setId(UUID.randomUUID());
    entity.setServiceId(serviceId);
    entity.setCredentialType(CREDENTIAL_TYPE_API_KEY);
    entity.setLabel(normalizeNullable(label));
    entity.setApiKeyPrefix(prefix);
    entity.setSecretReference(secretReference);
    entity.setStatus(STATUS_ACTIVE);
    entity.setIssuedAt(now);
    entity.setExpiresAt(expiresAt);
    entity.setRevokedAt(null);
    entity.setIssuedBy(issuedBy);
    entity.setRevokedBy(null);
    return entity;
  }

  // ============================================================
  // BUSINESS METHODS
  // ============================================================

  public void revoke(UUID actorId, Instant now) {
    Objects.requireNonNull(actorId, "actorId");
    Objects.requireNonNull(now, "now");
    this.status = STATUS_REVOKED;
    this.revokedAt = now;
    this.revokedBy = actorId;
  }

  // ============================================================
  // QUERY HELPERS
  // ============================================================

  public boolean activeAt(Instant now) {
    Objects.requireNonNull(now, "now");
    return STATUS_ACTIVE.equalsIgnoreCase(status)
        && revokedAt == null
        && (expiresAt == null || expiresAt.isAfter(now));
  }

  public boolean revoked() {
    return revokedAt != null || STATUS_REVOKED.equalsIgnoreCase(status);
  }

  // ============================================================
  // VALIDATION HELPERS
  // ============================================================

  private static void validateApiKeyPrefix(String value) {
    if (value.length() < API_KEY_PREFIX_MIN || value.length() > API_KEY_PREFIX_MAX) {
      throw new IllegalArgumentException(
          "apiKeyPrefix must be " + API_KEY_PREFIX_MIN + "-" + API_KEY_PREFIX_MAX + " characters");
    }
  }

  private static void validateSecretReference(String value) {
    String normalized = value.trim();
    if (normalized.isBlank()) {
      throw new IllegalArgumentException("SecretReference value cannot be blank");
    }
    if (normalized.length() > SECRET_REFERENCE_MAX) {
      throw new IllegalArgumentException(
          "SecretReference value cannot exceed " + SECRET_REFERENCE_MAX + " characters");
    }
  }

  private static String normalizeNullable(String value) {
    if (value == null || value.isBlank()) {
      return null;
    }
    return value.trim();
  }
}
