package com.workflowplatform.core.integration.entity;

import com.workflowplatform.core.integration.entity.enums.CommunicationMode;
import com.workflowplatform.core.integration.entity.enums.ConnectionStatus;
import com.workflowplatform.core.integration.entity.enums.ServiceStatus;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@Entity
@Table(
    name = "services",
    uniqueConstraints =
        @UniqueConstraint(
            name = "uk_services_env_name",
            columnNames = {"environment_id", "name"}))
@Getter
@Setter
@NoArgsConstructor
public class ServiceEntity {

  private static final Pattern SERVICE_ID_PATTERN = Pattern.compile("^[a-z0-9_-]{1,64}$");
  private static final Pattern KAFKA_TOPIC_PATTERN = Pattern.compile("^[a-zA-Z0-9._-]+$");
  private static final int DISPLAY_NAME_MIN = 2;
  private static final int DISPLAY_NAME_MAX = 120;
  private static final int DESCRIPTION_MAX = 2000;
  private static final int MAX_CONCURRENT_MIN = 1;
  private static final int MAX_CONCURRENT_MAX = 10_000;
  private static final BigDecimal MAX_TASKS_MIN = BigDecimal.ZERO;
  private static final BigDecimal MAX_TASKS_MAX = BigDecimal.valueOf(50_000);
  private static final int KAFKA_TOPIC_MAX_LENGTH = 255;

  @Id private UUID id;

  @Column(name = "environment_id", nullable = false)
  private UUID environmentId;

  @Column(name = "name", nullable = false)
  private String name;

  @Column(name = "display_name", nullable = false)
  private String displayName;

  @Column(name = "description", columnDefinition = "TEXT")
  private String description;

  @Column(name = "owner_team_id")
  private UUID ownerTeamId;

  @Column(name = "status", nullable = false, length = 50)
  private String status;

  @Column(name = "communication_mode", nullable = false, length = 50)
  private String communicationMode;

  @Column(name = "kafka_command_topic")
  private String kafkaCommandTopic;

  @Column(name = "kafka_result_topic")
  private String kafkaResultTopic;

  @Column(name = "max_concurrent_tasks")
  private Integer maxConcurrentTasks;

  @Column(name = "max_tasks_per_second", precision = 10, scale = 2)
  private BigDecimal maxTasksPerSecond;

  /**
   * @deprecated Legacy từ cơ chế REST polling. Cơ chế mới dùng worker registry (Redis / memory) làm
   *     source of truth cho runtime state. Field này không còn được cập nhật. Sẽ xóa trong refactor
   *     tương lai.
   */
  @Deprecated
  @Column(name = "last_heartbeat_at")
  private Instant lastHeartbeatAt;

  /**
   * @deprecated Legacy từ cơ chế REST polling. FE derive connection status từ worker registry. Sẽ
   *     xóa trong refactor tương lai.
   */
  @Deprecated
  @Column(name = "connection_status", nullable = false, length = 50)
  private String connectionStatus;

  @Column(name = "created_by")
  private UUID createdBy;

  @Column(name = "deleted_at")
  private Instant deletedAt;

  @CreationTimestamp
  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @UpdateTimestamp
  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  // ============================================================
  // FACTORY
  // ============================================================

  public static ServiceEntity create(
      UUID environmentId,
      String serviceId,
      String displayName,
      String description,
      UUID ownerTeamId,
      CommunicationMode communicationMode,
      String kafkaCommandTopic,
      String kafkaResultTopic,
      Integer maxConcurrentTasks,
      BigDecimal maxTasksPerSecond,
      UUID actorId,
      Instant now) {

    Objects.requireNonNull(environmentId, "environmentId");
    Objects.requireNonNull(ownerTeamId, "ownerTeamId");
    Objects.requireNonNull(actorId, "actorId");
    Objects.requireNonNull(now, "now");

    // Validate serviceId
    String normalizedName = normalizeServiceName(serviceId);

    // Validate displayName
    String normalizedDisplayName = normalizeDisplayName(displayName);

    // Validate description
    String normalizedDescription = normalizeDescription(description);

    // Validate maxConcurrentTasks
    Integer normalizedMaxConcurrent =
        maxConcurrentTasks == null ? 10 : validateMaxConcurrentTasks(maxConcurrentTasks);

    // Validate maxTasksPerSecond
    BigDecimal normalizedMaxTasks =
        maxTasksPerSecond == null
            ? BigDecimal.valueOf(100.0)
            : validateMaxTasksPerSecond(maxTasksPerSecond);

    // Kafka topic validation (chỉ khi mode = KAFKA)
    String normalizedCommandTopic = null;
    String normalizedResultTopic = null;
    if (communicationMode == CommunicationMode.KAFKA) {
      normalizedCommandTopic = normalizeKafkaTopic(kafkaCommandTopic);
      normalizedResultTopic = normalizeKafkaTopic(kafkaResultTopic);
    }

    ServiceEntity entity = new ServiceEntity();
    entity.setId(UUID.randomUUID());
    entity.setEnvironmentId(environmentId);
    entity.setName(normalizedName);
    entity.setDisplayName(normalizedDisplayName);
    entity.setDescription(normalizedDescription);
    entity.setOwnerTeamId(ownerTeamId);
    entity.setStatus(ServiceStatus.INACTIVE.dbValue());
    entity.setCommunicationMode(communicationMode.dbValue());
    entity.setKafkaCommandTopic(normalizedCommandTopic);
    entity.setKafkaResultTopic(normalizedResultTopic);
    entity.setMaxConcurrentTasks(normalizedMaxConcurrent);
    entity.setMaxTasksPerSecond(normalizedMaxTasks);
    entity.setLastHeartbeatAt(null);
    entity.setConnectionStatus(ConnectionStatus.OFFLINE.dbValue());
    entity.setCreatedBy(actorId);
    entity.setDeletedAt(null);
    return entity;
  }

  // ============================================================
  // BUSINESS METHODS
  // ============================================================

  public void activate() {
    this.status = ServiceStatus.ACTIVE.dbValue();
  }

  public void deactivate() {
    this.status = ServiceStatus.INACTIVE.dbValue();
    this.connectionStatus = ConnectionStatus.OFFLINE.dbValue();
  }

  public void delete(Instant now) {
    this.status = ServiceStatus.DELETED.dbValue();
    this.connectionStatus = ConnectionStatus.OFFLINE.dbValue();
    this.deletedAt = now;
  }

  public void heartbeat(Instant now) {
    this.lastHeartbeatAt = now;
    this.connectionStatus = ConnectionStatus.ONLINE.dbValue();
  }

  public void update(
      String nextDisplayName,
      String nextDescription,
      UUID nextOwnerTeamId,
      Integer nextMaxConcurrentTasks,
      BigDecimal nextMaxTasksPerSecond) {

    this.displayName = normalizeDisplayName(nextDisplayName);
    this.description = normalizeDescription(nextDescription);
    this.ownerTeamId = nextOwnerTeamId;
    this.maxConcurrentTasks =
        nextMaxConcurrentTasks == null ? 10 : validateMaxConcurrentTasks(nextMaxConcurrentTasks);
    this.maxTasksPerSecond =
        nextMaxTasksPerSecond == null
            ? BigDecimal.valueOf(100.0)
            : validateMaxTasksPerSecond(nextMaxTasksPerSecond);
    // name (serviceId) — bất biến
    // communicationMode, kafka topics — bất biến
  }

  // ============================================================
  // QUERY HELPERS
  // ============================================================

  public ServiceStatus statusEnum() {
    return ServiceStatus.from(this.status);
  }

  public CommunicationMode communicationModeEnum() {
    return CommunicationMode.from(this.communicationMode);
  }

  public ConnectionStatus connectionStatusEnum() {
    return ConnectionStatus.from(this.connectionStatus);
  }

  public boolean isDeleted() {
    return this.deletedAt != null;
  }

  // ============================================================
  // VALIDATION HELPERS
  // ============================================================

  private static String normalizeServiceName(String value) {
    if (value == null || value.isBlank()) {
      throw BusinessException.of(
          ErrorCode.SERVICE_ID_REQUIRED,
          "Mã định danh Service ID là bắt buộc và không được để trống.");
    }
    String normalized = value.trim().toLowerCase(Locale.ROOT);
    if (!SERVICE_ID_PATTERN.matcher(normalized).matches()) {
      throw BusinessException.of(
          ErrorCode.INVALID_SERVICE_NAME,
          "Service ID '"
              + normalized
              + "' không hợp lệ. Phải có độ dài từ 1 đến 64 "
              + "ký tự và chỉ chứa chữ thường không dấu, số, dấu gạch ngang "
              + "hoặc gạch dưới.");
    }
    return normalized;
  }

  private static String normalizeDisplayName(String value) {
    if (value == null || value.isBlank()) {
      throw BusinessException.of(
          ErrorCode.VALIDATION_ERROR, "Tên hiển thị của Service không được để trống.");
    }
    String normalized = value.replaceAll("\\s+", " ").trim();
    if (normalized.length() < DISPLAY_NAME_MIN || normalized.length() > DISPLAY_NAME_MAX) {
      throw BusinessException.of(
          ErrorCode.VALIDATION_ERROR,
          "Tên hiển thị của Service phải có độ dài từ "
              + DISPLAY_NAME_MIN
              + " đến "
              + DISPLAY_NAME_MAX
              + " ký tự.");
    }
    return normalized;
  }

  private static String normalizeDescription(String value) {
    if (value == null) {
      return null;
    }
    String normalized = value.trim();
    if (normalized.length() > DESCRIPTION_MAX) {
      throw BusinessException.of(
          ErrorCode.VALIDATION_ERROR,
          "Mô tả của Service không được vượt quá " + DESCRIPTION_MAX + " ký tự.");
    }
    return normalized.isEmpty() ? null : normalized;
  }

  private static Integer validateMaxConcurrentTasks(Integer value) {
    if (value < MAX_CONCURRENT_MIN || value > MAX_CONCURRENT_MAX) {
      throw BusinessException.of(
          ErrorCode.INVALID_LOAD_LIMIT,
          "Số task xử lý đồng thời tối đa (maxConcurrentTasks) phải nằm trong "
              + "khoảng từ "
              + MAX_CONCURRENT_MIN
              + " đến "
              + MAX_CONCURRENT_MAX
              + ".");
    }
    return value;
  }

  private static BigDecimal validateMaxTasksPerSecond(BigDecimal value) {
    if (value.compareTo(MAX_TASKS_MIN) <= 0 || value.compareTo(MAX_TASKS_MAX) > 0) {
      throw BusinessException.of(
          ErrorCode.INVALID_LOAD_LIMIT,
          "Tốc độ kéo việc tối đa mỗi giây (maxTasksPerSecond) phải lớn hơn 0 và "
              + "không vượt quá "
              + MAX_TASKS_MAX
              + ".");
    }
    return value;
  }

  private static String normalizeKafkaTopic(String value) {
    if (value == null) {
      return null;
    }
    String normalized = value.trim();
    if (normalized.isEmpty()) {
      return null;
    }
    if (normalized.length() > KAFKA_TOPIC_MAX_LENGTH
        || !KAFKA_TOPIC_PATTERN.matcher(normalized).matches()) {
      throw BusinessException.of(
          ErrorCode.INVALID_TRANSPORT_CONFIG,
          "Tên Kafka Topic '"
              + normalized
              + "' không hợp lệ. Độ dài tối đa "
              + KAFKA_TOPIC_MAX_LENGTH
              + " ký tự và chỉ chứa chữ, số, "
              + "dấu '.', '_' hoặc '-'.");
    }
    return normalized;
  }
}
