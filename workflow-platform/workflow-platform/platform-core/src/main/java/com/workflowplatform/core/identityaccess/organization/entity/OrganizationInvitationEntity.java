package com.workflowplatform.core.identityaccess.organization.entity;

import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(name = "organization_invitations")
@Getter
@Setter
@NoArgsConstructor
public class OrganizationInvitationEntity {

  public static final String ROLE_OWNER = "owner";
  public static final String ROLE_MEMBER = "member";

  @Id private UUID id;

  @Column(name = "organization_id", nullable = false)
  private UUID organizationId;

  @Column(name = "email", nullable = false, length = 255)
  private String email;

  @Column(name = "role", nullable = false, length = 16)
  private String role;

  @Column(name = "token_hash", nullable = false, length = 64)
  private String tokenHash;

  @Column(name = "invited_by", nullable = false)
  private UUID invitedBy;

  @Column(name = "expires_at", nullable = false)
  private Instant expiresAt;

  @Column(name = "accepted_at")
  private Instant acceptedAt;

  @Column(name = "revoked_at")
  private Instant revokedAt;

  @CreationTimestamp
  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  public static OrganizationInvitationEntity create(
      UUID organizationId,
      String email,
      String role,
      String tokenHash,
      UUID invitedBy,
      Instant expiresAt,
      Instant now) {
    Objects.requireNonNull(organizationId, "organizationId");
    Objects.requireNonNull(invitedBy, "invitedBy");
    Objects.requireNonNull(expiresAt, "expiresAt");
    Objects.requireNonNull(now, "now");

    OrganizationInvitationEntity entity = new OrganizationInvitationEntity();
    entity.setId(UUID.randomUUID());
    entity.setOrganizationId(organizationId);
    entity.setEmail(normalizeEmail(email));
    entity.setRole(validateRole(role));
    entity.setTokenHash(requireNonBlank(tokenHash, "tokenHash"));
    entity.setInvitedBy(invitedBy);
    entity.setExpiresAt(expiresAt);
    return entity;
  }

  public void accept(Instant now) {
    ensureUsable(now);
    this.acceptedAt = now;
  }

  public void revoke(Instant now) {
    if (this.revokedAt != null || this.acceptedAt != null) return;
    this.revokedAt = now;
  }

  public boolean isUsable(Instant now) {
    return acceptedAt == null && revokedAt == null && expiresAt.isAfter(now);
  }

  public void assertUsable(Instant now) {
    ensureUsable(now);
  }

  public boolean isExpired(Instant now) {
    return !expiresAt.isAfter(now);
  }

  private void ensureUsable(Instant now) {
    if (acceptedAt != null) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "INVITATION_ALREADY_ACCEPTED");
    }
    if (revokedAt != null) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "INVITATION_REVOKED");
    }
    if (isExpired(now)) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "INVITATION_EXPIRED");
    }
  }

  private static String normalizeEmail(String value) {
    if (value == null || value.isBlank()) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "INVITATION_EMAIL_REQUIRED");
    }
    return value.trim().toLowerCase(Locale.ROOT);
  }

  private static String validateRole(String value) {
    if (value == null || value.isBlank()) return ROLE_MEMBER;
    String normalized = value.trim().toLowerCase(Locale.ROOT);
    if (!normalized.equals(ROLE_OWNER) && !normalized.equals(ROLE_MEMBER)) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "INVITATION_ROLE_INVALID");
    }
    return normalized;
  }

  private static String requireNonBlank(String value, String field) {
    if (value == null || value.isBlank()) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, field + "_REQUIRED");
    }
    return value;
  }
}
