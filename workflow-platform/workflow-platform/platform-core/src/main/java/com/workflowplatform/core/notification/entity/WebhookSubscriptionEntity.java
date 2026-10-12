package com.workflowplatform.core.notification.entity;

import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@Entity
@Table(name = "webhook_subscriptions")
@Getter
@Setter
@NoArgsConstructor
public class WebhookSubscriptionEntity {

  @Id private UUID id;

  @Column(name = "environment_id", nullable = false)
  private UUID environmentId;

  @Column(name = "target_url", nullable = false, columnDefinition = "TEXT")
  private String targetUrl;

  @Column(name = "event_types_json", nullable = false, columnDefinition = "TEXT")
  private String eventTypesJson;

  @Column(name = "description", columnDefinition = "TEXT")
  private String description;

  @Column(name = "scope_team_id")
  private UUID scopeTeamId;

  @Column(name = "scope_process_definition_id")
  private UUID scopeProcessDefinitionId;

  @Column(name = "secret_encrypted", nullable = false, columnDefinition = "TEXT")
  private String secretEncrypted;

  @Column(name = "active", nullable = false)
  private boolean active;

  @Column(name = "created_by")
  private UUID createdBy;

  @CreationTimestamp
  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @UpdateTimestamp
  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  // ============================================================
  // FACTORY
  // ============================================================

  public static WebhookSubscriptionEntity create(
      UUID environmentId,
      String targetUrl,
      List<String> eventTypes,
      String description,
      UUID scopeProcessDefinitionId,
      String secretEncrypted,
      UUID createdBy,
      Instant now) {

    Objects.requireNonNull(environmentId, "environmentId");
    Objects.requireNonNull(now, "now");

    WebhookSubscriptionEntity entity = new WebhookSubscriptionEntity();
    entity.setId(UUID.randomUUID());
    entity.setEnvironmentId(environmentId);
    entity.setTargetUrl(validateTargetUrl(targetUrl));
    entity.setEventTypesJson(serializeEventTypes(eventTypes));
    entity.setDescription(normalizeNullable(description));
    entity.setScopeProcessDefinitionId(scopeProcessDefinitionId);
    entity.setSecretEncrypted(secretEncrypted);
    entity.setActive(true);
    entity.setCreatedBy(createdBy);
    return entity;
  }

  // ============================================================
  // BUSINESS METHODS
  // ============================================================

  public List<String> eventTypes() {
    if (eventTypesJson == null || eventTypesJson.isBlank()) {
      return List.of();
    }
    return List.of(eventTypesJson.split(","));
  }

  // ============================================================
  // VALIDATION
  // ============================================================

  private static String validateTargetUrl(String value) {
    if (value == null || value.isBlank()) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "Webhook target URL is required");
    }
    String normalized = value.trim();
    if (!normalized.startsWith("http://") && !normalized.startsWith("https://")) {
      throw BusinessException.of(
          ErrorCode.VALIDATION_ERROR, "Webhook target URL must start with http:// or https://");
    }
    return normalized;
  }

  private static String serializeEventTypes(List<String> eventTypes) {
    if (eventTypes == null || eventTypes.isEmpty()) {
      return "";
    }
    return String.join(
        ",",
        eventTypes.stream()
            .filter(Objects::nonNull)
            .map(String::trim)
            .filter(s -> !s.isEmpty())
            .distinct()
            .toList());
  }

  private static String normalizeNullable(String value) {
    if (value == null || value.isBlank()) {
      return null;
    }
    return value.trim();
  }
}
