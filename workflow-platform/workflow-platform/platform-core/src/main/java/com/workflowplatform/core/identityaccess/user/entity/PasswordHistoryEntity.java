package com.workflowplatform.core.identityaccess.user.entity;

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
@Table(name = "user_password_history")
@Getter
@Setter
@NoArgsConstructor
public class PasswordHistoryEntity {

  @Id private UUID id;

  @Column(name = "user_id", nullable = false)
  private UUID userId;

  @Column(name = "password_hash", nullable = false)
  private String passwordHash;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  public static PasswordHistoryEntity create(UUID userId, String passwordHash, Instant createdAt) {
    PasswordHistoryEntity entity = new PasswordHistoryEntity();
    entity.setId(UUID.randomUUID());
    entity.setUserId(Objects.requireNonNull(userId, "userId"));
    entity.setPasswordHash(Objects.requireNonNull(passwordHash, "passwordHash"));
    entity.setCreatedAt(Objects.requireNonNull(createdAt, "createdAt"));
    return entity;
  }
}
