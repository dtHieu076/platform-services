package com.workflowplatform.core.topic.entity;

import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.topic.entity.enums.TopicStatus;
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
import org.hibernate.annotations.UpdateTimestamp;

@Entity
@Table(name = "topics")
@Getter
@Setter
@NoArgsConstructor
public class TopicEntity {

  private static final int NAME_MAX_LENGTH = 255;
  private static final int DESCRIPTION_MAX_LENGTH = 1000;

  @Id private UUID id;

  @Column(name = "environment_id")
  private UUID environmentId;

  @Column(name = "name")
  private String name;

  @Column(name = "description", columnDefinition = "TEXT")
  private String description;

  @Column(name = "owner_team_id")
  private UUID ownerTeamId;

  @Column(name = "status")
  private String status;

  @CreationTimestamp
  @Column(name = "created_at", updatable = false)
  private Instant createdAt;

  @UpdateTimestamp
  @Column(name = "updated_at")
  private Instant updatedAt;

  // ============================================================
  // FACTORY
  // ============================================================

  public static TopicEntity create(
      UUID environmentId, String name, String description, UUID ownerTeamId, Instant now) {

    Objects.requireNonNull(environmentId, "environmentId");
    Objects.requireNonNull(name, "name");

    String normalizedName = validateName(name);
    String normalizedDescription = normalizeDescription(description);

    TopicEntity entity = new TopicEntity();
    entity.setId(UUID.randomUUID());
    entity.setEnvironmentId(environmentId);
    entity.setName(normalizedName);
    entity.setDescription(normalizedDescription);
    entity.setOwnerTeamId(ownerTeamId);
    entity.setStatus(TopicStatus.ACTIVE.dbValue());
    return entity;
  }

  // ============================================================
  // QUERY HELPERS
  // ============================================================

  public TopicStatus statusEnum() {
    return TopicStatus.from(this.status);
  }

  public boolean isActive() {
    return statusEnum().isActive();
  }

  // ============================================================
  // VALIDATION HELPERS
  // ============================================================

  private static String validateName(String value) {
    String normalized = value.trim();
    if (normalized.isEmpty()) {
      throw BusinessException.of(ErrorCode.TOPIC_NOT_FOUND, "TOPIC_NAME_REQUIRED");
    }
    if (normalized.length() > NAME_MAX_LENGTH) {
      throw BusinessException.of(
          ErrorCode.VALIDATION_ERROR,
          "Topic name must not exceed " + NAME_MAX_LENGTH + " characters");
    }
    return normalized;
  }

  private static String normalizeDescription(String value) {
    if (value == null) {
      return null;
    }
    String normalized = value.trim();
    if (normalized.isEmpty()) {
      return null;
    }
    if (normalized.length() > DESCRIPTION_MAX_LENGTH) {
      throw BusinessException.of(
          ErrorCode.VALIDATION_ERROR,
          "Topic description must not exceed " + DESCRIPTION_MAX_LENGTH + " characters");
    }
    return normalized;
  }
}
