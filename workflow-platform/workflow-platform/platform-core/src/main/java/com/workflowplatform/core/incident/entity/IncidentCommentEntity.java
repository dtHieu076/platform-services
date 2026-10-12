package com.workflowplatform.core.incident.entity;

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
@Table(name = "incident_comments")
@Getter
@Setter
@NoArgsConstructor
public class IncidentCommentEntity {

  private static final int CONTENT_MIN_LENGTH = 1;
  private static final int CONTENT_MAX_LENGTH = 2000;

  @Id private UUID id;

  @Column(name = "incident_id", nullable = false)
  private UUID incidentId;

  @Column(name = "content", nullable = false, columnDefinition = "TEXT")
  private String content;

  @Column(name = "created_by", nullable = false)
  private UUID createdBy;

  @CreationTimestamp
  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  // ============================================================
  // FACTORY
  // ============================================================

  public static IncidentCommentEntity create(UUID incidentId, String content, UUID createdBy) {

    Objects.requireNonNull(incidentId, "incidentId");
    Objects.requireNonNull(createdBy, "createdBy");
    validateContent(content);

    IncidentCommentEntity entity = new IncidentCommentEntity();
    entity.setId(UUID.randomUUID());
    entity.setIncidentId(incidentId);
    entity.setContent(content.trim());
    entity.setCreatedBy(createdBy);
    return entity;
  }

  // ============================================================
  // VALIDATION
  // ============================================================

  private static void validateContent(String content) {
    if (content == null || content.trim().isEmpty()) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "Comment content is required");
    }
    if (content.length() > CONTENT_MAX_LENGTH) {
      throw BusinessException.of(
          ErrorCode.VALIDATION_ERROR,
          "Comment content must not exceed " + CONTENT_MAX_LENGTH + " characters");
    }
  }
}
