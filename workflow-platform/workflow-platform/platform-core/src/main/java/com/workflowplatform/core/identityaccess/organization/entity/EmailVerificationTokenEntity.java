package com.workflowplatform.core.identityaccess.organization.entity;

import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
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
import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(name = "email_verification_tokens")
@Getter
@Setter
@NoArgsConstructor
public class EmailVerificationTokenEntity {

  @Id private UUID id;

  @Column(name = "user_id", nullable = false)
  private UUID userId;

  @Column(name = "token_hash", nullable = false, length = 64)
  private String tokenHash;

  @Column(name = "expires_at", nullable = false)
  private Instant expiresAt;

  @Column(name = "used_at")
  private Instant usedAt;

  @CreationTimestamp
  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  public static EmailVerificationTokenEntity create(
      UUID userId, String tokenHash, Instant expiresAt, Instant now) {
    Objects.requireNonNull(userId, "userId");
    Objects.requireNonNull(expiresAt, "expiresAt");
    Objects.requireNonNull(now, "now");

    EmailVerificationTokenEntity entity = new EmailVerificationTokenEntity();
    entity.setId(UUID.randomUUID());
    entity.setUserId(userId);
    entity.setTokenHash(requireNonBlank(tokenHash, "tokenHash"));
    entity.setExpiresAt(expiresAt);
    return entity;
  }

  public void markUsed(Instant now) {
    ensureUsable(now);
    this.usedAt = now;
  }

  public boolean isUsable(Instant now) {
    return usedAt == null && expiresAt.isAfter(now);
  }

  private void ensureUsable(Instant now) {
    if (usedAt != null) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "EMAIL_TOKEN_ALREADY_USED");
    }
    if (!expiresAt.isAfter(now)) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "EMAIL_TOKEN_EXPIRED");
    }
  }

  private static String requireNonBlank(String value, String field) {
    if (value == null || value.isBlank()) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, field + "_REQUIRED");
    }
    return value;
  }
}