package com.workflowplatform.core.identityaccess.authentication.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "refresh_token_sessions")
@Getter
@Setter
@NoArgsConstructor
public class RefreshTokenSessionEntity {

  @Id private UUID id;

  @Column(name = "user_id", nullable = false)
  private UUID userId;

  @Column(name = "token_hash", nullable = false, unique = true, length = 64)
  private String tokenHash;

  @Column(name = "family_id", nullable = false)
  private UUID familyId;

  @Column(name = "parent_token_id")
  private UUID parentTokenId;

  @Column(name = "replaced_by_token_id")
  private UUID replacedByTokenId;

  @Column(name = "issued_at", nullable = false)
  private Instant issuedAt;

  @Column(name = "expires_at", nullable = false)
  private Instant expiresAt;

  @Column(name = "absolute_expires_at", nullable = false)
  private Instant absoluteExpiresAt;

  @Column(name = "rotated_at")
  private Instant rotatedAt;

  @Column(name = "revoked_at")
  private Instant revokedAt;

  @Column(name = "revocation_reason", length = 100)
  private String revocationReason;

  @Column(name = "created_ip", length = 64)
  private String createdIp;

  @Column(name = "user_agent", length = 512)
  private String userAgent;

  // ============================================================
  // FACTORY
  // ============================================================

  public static RefreshTokenSessionEntity create(
      UUID id,
      UUID userId,
      String tokenHash,
      UUID familyId,
      UUID parentTokenId,
      Instant issuedAt,
      Instant expiresAt,
      Instant absoluteExpiresAt,
      String createdIp,
      String userAgent) {

    Objects.requireNonNull(id, "id");
    Objects.requireNonNull(userId, "userId");
    Objects.requireNonNull(tokenHash, "tokenHash");
    Objects.requireNonNull(familyId, "familyId");
    Objects.requireNonNull(issuedAt, "issuedAt");
    Objects.requireNonNull(expiresAt, "expiresAt");
    Objects.requireNonNull(absoluteExpiresAt, "absoluteExpiresAt");

    RefreshTokenSessionEntity entity = new RefreshTokenSessionEntity();
    entity.setId(id);
    entity.setUserId(userId);
    entity.setTokenHash(tokenHash);
    entity.setFamilyId(familyId);
    entity.setParentTokenId(parentTokenId);
    entity.setIssuedAt(issuedAt);
    entity.setExpiresAt(expiresAt);
    entity.setAbsoluteExpiresAt(absoluteExpiresAt);
    entity.setCreatedIp(createdIp);
    entity.setUserAgent(userAgent);
    return entity;
  }

  // ============================================================
  // BUSINESS METHODS
  // ============================================================

  /** Đánh dấu phiên đã rotate — set rotatedAt + trỏ tới replacement id. */
  public void rotate(UUID replacementId, Instant now) {
    this.rotatedAt = now;
    this.replacedByTokenId = replacementId;
  }

  // ============================================================
  // QUERY HELPERS
  // ============================================================

  public boolean activeAt(Instant now) {
    return revokedAt == null
        && rotatedAt == null
        && now.isBefore(expiresAt)
        && now.isBefore(absoluteExpiresAt);
  }

  public boolean rotated() {
    return rotatedAt != null;
  }
}
