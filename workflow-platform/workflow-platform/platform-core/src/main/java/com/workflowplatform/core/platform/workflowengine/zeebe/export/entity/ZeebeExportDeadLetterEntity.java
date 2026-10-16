package com.workflowplatform.core.platform.workflowengine.zeebe.export.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "zeebe_export_dead_letters")
@Getter
@Setter
@NoArgsConstructor
public class ZeebeExportDeadLetterEntity {

  @Id private UUID id;

  @Column(name = "wal_sequence", nullable = false)
  private long walSequence;

  @Column(name = "value_type", nullable = false, length = 50)
  private String valueType;

  @Column(name = "intent", length = 50)
  private String intent;

  @Column(name = "record_key")
  private Long recordKey;

  @Column(name = "process_instance_key")
  private Long processInstanceKey;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "payload", nullable = false, columnDefinition = "jsonb")
  private Map<String, Object> payload;

  @Column(name = "reason", nullable = false, columnDefinition = "TEXT")
  private String reason;

  @Column(name = "error_class", length = 255)
  private String errorClass;

  @Column(name = "error_message", columnDefinition = "TEXT")
  private String errorMessage;

  @CreationTimestamp
  @Column(name = "failed_at", nullable = false, updatable = false)
  private Instant failedAt;

  @Column(name = "retry_count", nullable = false)
  private int retryCount;

  @Column(name = "resolved_at")
  private Instant resolvedAt;

  public static ZeebeExportDeadLetterEntity create(
      long walSequence,
      String valueType,
      String intent,
      Long recordKey,
      Long processInstanceKey,
      Map<String, Object> payload,
      String reason,
      String errorClass,
      String errorMessage) {

    Objects.requireNonNull(valueType, "valueType");
    Objects.requireNonNull(reason, "reason");

    ZeebeExportDeadLetterEntity e = new ZeebeExportDeadLetterEntity();
    e.setId(UUID.randomUUID());
    e.setWalSequence(walSequence);
    e.setValueType(valueType);
    e.setIntent(intent);
    e.setRecordKey(recordKey);
    e.setProcessInstanceKey(processInstanceKey);
    e.setPayload(payload == null ? Map.of() : Map.copyOf(payload));
    e.setReason(reason);
    e.setErrorClass(errorClass);
    e.setErrorMessage(truncate(errorMessage, 8000));
    e.setRetryCount(0);
    return e;
  }

  private static String truncate(String v, int max) {
    if (v == null) return null;
    return v.length() > max ? v.substring(0, max) : v;
  }
}
