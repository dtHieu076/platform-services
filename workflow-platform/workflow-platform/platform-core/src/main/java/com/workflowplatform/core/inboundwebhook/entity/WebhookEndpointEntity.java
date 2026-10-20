package com.workflowplatform.core.inboundwebhook.entity;

import com.workflowplatform.core.inboundwebhook.entity.enums.SignatureAlgorithm;
import com.workflowplatform.core.inboundwebhook.entity.enums.WebhookActionType;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "webhook_endpoints")
@Getter
@Setter
@NoArgsConstructor
public class WebhookEndpointEntity {

  private static final int NAME_MAX = 255;
  private static final int DESCRIPTION_MAX = 2000;
  private static final int RATE_LIMIT_MIN = 1;
  private static final int RATE_LIMIT_MAX = 100_000;

  @Id private UUID id;

  @Column(name = "environment_id", nullable = false)
  private UUID environmentId;

  @Column(name = "name", nullable = false, length = NAME_MAX)
  private String name;

  @Column(name = "description", columnDefinition = "TEXT")
  private String description;

  @Column(name = "provider", nullable = false, length = 50)
  private String provider;

  @Column(name = "path_secret", nullable = false, length = 64, unique = true)
  private String pathSecret;

  @Column(name = "checksum_key_encrypted", nullable = false, columnDefinition = "TEXT")
  private String checksumKeyEncrypted;

  @Column(name = "checksum_key_prefix", nullable = false, length = 16)
  private String checksumKeyPrefix;

  @Column(name = "signature_header", nullable = false, length = 100)
  private String signatureHeader;

  @Column(name = "signature_algorithm", nullable = false, length = 50)
  private String signatureAlgorithm;

  @Column(name = "action_type", nullable = false, length = 50)
  private String actionType;

  @Column(name = "target_process_key", length = 255)
  private String targetProcessKey;

  @Column(name = "target_message_name", length = 255)
  private String targetMessageName;

  @Column(name = "target_signal_name", length = 255)
  private String targetSignalName;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "payload_mapping_json", columnDefinition = "jsonb")
  private Map<String, String> payloadMapping;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "ip_allowlist_json", columnDefinition = "jsonb")
  private List<String> ipAllowlist;

  @Column(name = "rate_limit_per_min", nullable = false)
  private Integer rateLimitPerMin;

  @Column(name = "enabled", nullable = false)
  private boolean enabled;

  @Column(name = "owner_team_id")
  private UUID ownerTeamId;

  @Column(name = "created_by")
  private UUID createdBy;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  @Column(name = "disabled_at")
  private Instant disabledAt;

  @Column(name = "deleted_at")
  private Instant deletedAt;

  // ============================================================
  // FACTORY
  // ============================================================

  public static WebhookEndpointEntity createNew(
      UUID environmentId,
      String name,
      String description,
      String provider,
      String pathSecret,
      String checksumKeyEncrypted,
      String checksumKeyPrefix,
      String signatureHeader,
      SignatureAlgorithm signatureAlgorithm,
      WebhookActionType actionType,
      String targetProcessKey,
      String targetMessageName,
      String targetSignalName,
      Map<String, String> payloadMapping,
      List<String> ipAllowlist,
      Integer rateLimitPerMin,
      UUID ownerTeamId,
      UUID createdBy,
      Instant now) {

    Objects.requireNonNull(environmentId, "environmentId");
    Objects.requireNonNull(actionType, "actionType");
    Objects.requireNonNull(signatureAlgorithm, "signatureAlgorithm");
    Objects.requireNonNull(now, "now");

    WebhookEndpointEntity entity = new WebhookEndpointEntity();
    entity.setId(UUID.randomUUID());
    entity.setEnvironmentId(environmentId);
    entity.setName(validateName(name));
    entity.setDescription(normalizeDescription(description));
    entity.setProvider(requireNonBlank(provider, "provider"));
    entity.setPathSecret(requireNonBlank(pathSecret, "pathSecret"));
    entity.setChecksumKeyEncrypted(requireNonBlank(checksumKeyEncrypted, "checksumKeyEncrypted"));
    entity.setChecksumKeyPrefix(requireNonBlank(checksumKeyPrefix, "checksumKeyPrefix"));
    entity.setSignatureHeader(validateSignatureHeader(signatureHeader));
    entity.setSignatureAlgorithm(signatureAlgorithm.dbValue());
    entity.setActionType(actionType.dbValue());

    applyActionTarget(entity, actionType, targetProcessKey, targetMessageName, targetSignalName);

    entity.setPayloadMapping(copyMapping(payloadMapping));
    entity.setIpAllowlist(copyAllowlist(ipAllowlist));
    entity.setRateLimitPerMin(validateRateLimit(rateLimitPerMin));
    entity.setEnabled(true);
    entity.setOwnerTeamId(ownerTeamId);
    entity.setCreatedBy(createdBy);
    entity.setCreatedAt(now);
    entity.setUpdatedAt(now);
    entity.setDisabledAt(null);
    entity.setDeletedAt(null);
    return entity;
  }

  // ============================================================
  // BUSINESS METHODS
  // ============================================================

  /** Cập nhật metadata + target action. */
  public void update(
      String name,
      String description,
      WebhookActionType actionType,
      String targetProcessKey,
      String targetMessageName,
      String targetSignalName,
      Map<String, String> payloadMapping,
      List<String> ipAllowlist,
      Integer rateLimitPerMin,
      UUID ownerTeamId,
      String newChecksumKeyEncrypted,
      String newChecksumKeyPrefix,
      Instant now) {

    ensureNotDeleted();
    Objects.requireNonNull(now, "now");

    this.name = validateName(name);
    this.description = normalizeDescription(description);
    this.actionType = actionType.dbValue();
    applyActionTarget(this, actionType, targetProcessKey, targetMessageName, targetSignalName);
    this.payloadMapping = copyMapping(payloadMapping);
    this.ipAllowlist = copyAllowlist(ipAllowlist);
    this.rateLimitPerMin = validateRateLimit(rateLimitPerMin);
    this.ownerTeamId = ownerTeamId;

    if (newChecksumKeyEncrypted != null && !newChecksumKeyEncrypted.isBlank()) {
      this.checksumKeyEncrypted = newChecksumKeyEncrypted;
      this.checksumKeyPrefix = requireNonBlank(newChecksumKeyPrefix, "checksumKeyPrefix");
    }

    this.updatedAt = now;
  }

  public void rotateChecksumKey(String newEncrypted, String newPrefix, Instant now) {
    ensureNotDeleted();
    Objects.requireNonNull(now, "now");
    this.checksumKeyEncrypted = requireNonBlank(newEncrypted, "checksumKeyEncrypted");
    this.checksumKeyPrefix = requireNonBlank(newPrefix, "checksumKeyPrefix");
    this.updatedAt = now;
  }

  public void enable(Instant now) {
    ensureNotDeleted();
    this.enabled = true;
    this.disabledAt = null;
    this.updatedAt = now;
  }

  public void disable(Instant now) {
    ensureNotDeleted();
    this.enabled = false;
    this.disabledAt = now;
    this.updatedAt = now;
  }

  public void softDelete(Instant now) {
    if (this.deletedAt != null) {
      return;
    }
    this.enabled = false;
    this.deletedAt = now;
    this.updatedAt = now;
  }

  // ============================================================
  // QUERY HELPERS
  // ============================================================

  public WebhookActionType actionTypeEnum() {
    return WebhookActionType.from(this.actionType);
  }

  public SignatureAlgorithm signatureAlgorithmEnum() {
    return SignatureAlgorithm.from(this.signatureAlgorithm);
  }

  public boolean isDeleted() {
    return this.deletedAt != null;
  }

  // ============================================================
  // INTERNAL
  // ============================================================

  private void ensureNotDeleted() {
    if (isDeleted()) {
      throw BusinessException.of(
          ErrorCode.WEBHOOK_ENDPOINT_NOT_FOUND, "Webhook endpoint has been deleted");
    }
  }

  private static void applyActionTarget(
      WebhookEndpointEntity entity,
      WebhookActionType actionType,
      String processKey,
      String messageName,
      String signalName) {

    switch (actionType) {
      case START_PROCESS -> {
        entity.setTargetProcessKey(requireNonBlank(processKey, "targetProcessKey"));
        entity.setTargetMessageName(null);
        entity.setTargetSignalName(null);
      }
      case CORRELATE_MESSAGE -> {
        entity.setTargetProcessKey(null);
        entity.setTargetMessageName(requireNonBlank(messageName, "targetMessageName"));
        entity.setTargetSignalName(null);
      }
      case BROADCAST_SIGNAL -> {
        entity.setTargetProcessKey(null);
        entity.setTargetMessageName(null);
        entity.setTargetSignalName(requireNonBlank(signalName, "targetSignalName"));
      }
    }
  }

  private static String validateName(String value) {
    if (value == null || value.isBlank()) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "Webhook endpoint name is required");
    }
    String normalized = value.replaceAll("\\s+", " ").trim();
    if (normalized.length() > NAME_MAX) {
      throw BusinessException.of(
          ErrorCode.VALIDATION_ERROR, "Webhook endpoint name must not exceed " + NAME_MAX);
    }
    return normalized;
  }

  private static String normalizeDescription(String value) {
    if (value == null) return null;
    String normalized = value.trim();
    if (normalized.isEmpty()) return null;
    if (normalized.length() > DESCRIPTION_MAX) {
      throw BusinessException.of(
          ErrorCode.VALIDATION_ERROR, "Description must not exceed " + DESCRIPTION_MAX);
    }
    return normalized;
  }

  private static String validateSignatureHeader(String value) {
    if (value == null || value.isBlank()) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "Signature header name is required");
    }
    String normalized = value.trim();
    if (normalized.length() > 100) {
      throw BusinessException.of(
          ErrorCode.VALIDATION_ERROR, "Signature header must not exceed 100 characters");
    }
    return normalized;
  }

  private static Integer validateRateLimit(Integer value) {
    if (value == null) {
      return 100;
    }
    if (value < RATE_LIMIT_MIN || value > RATE_LIMIT_MAX) {
      throw BusinessException.of(
          ErrorCode.VALIDATION_ERROR,
          "Rate limit per minute must be between " + RATE_LIMIT_MIN + " and " + RATE_LIMIT_MAX);
    }
    return value;
  }

  private static Map<String, String> copyMapping(Map<String, String> mapping) {
    if (mapping == null || mapping.isEmpty()) {
      return new LinkedHashMap<>();
    }
    return new LinkedHashMap<>(mapping);
  }

  private static List<String> copyAllowlist(List<String> allowlist) {
    if (allowlist == null || allowlist.isEmpty()) {
      return List.of();
    }
    return List.copyOf(allowlist);
  }

  private static String requireNonBlank(String value, String field) {
    if (value == null || value.isBlank()) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, field + "_REQUIRED");
    }
    return value.trim();
  }
}
