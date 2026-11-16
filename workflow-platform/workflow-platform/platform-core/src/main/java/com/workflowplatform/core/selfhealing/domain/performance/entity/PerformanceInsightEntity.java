package com.workflowplatform.core.selfhealing.domain.performance.entity;

import com.workflowplatform.core.selfhealing.domain.performance.enums.DiagnosisType;
import com.workflowplatform.core.selfhealing.domain.performance.enums.PerformanceInsightStatus;
import com.workflowplatform.core.selfhealing.domain.performance.vo.CorrelatedChange;
import com.workflowplatform.core.selfhealing.domain.performance.vo.SignalSnapshot;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Entity
@Table(name = "performance_insight")
public class PerformanceInsightEntity {

  @Id
  @Column(name = "id", nullable = false, updatable = false)
  private UUID id;

  @Column(name = "environment_id", nullable = false)
  private UUID environmentId;

  @Column(name = "provider_config_id")
  private UUID providerConfigId;

  @Column(name = "element_id", nullable = false, length = 255)
  private String elementId;

  @Column(name = "process_key", nullable = false)
  private String processKey;

  @Enumerated(EnumType.STRING)
  @Column(name = "diagnosis_type", nullable = false, length = 32)
  private DiagnosisType diagnosisType;

  @Column(name = "dedup_key", nullable = false, unique = true)
  private String dedupKey;

  @Column(name = "signal_breakdown", columnDefinition = "TEXT")
  private String signalBreakdown;

  @Column(name = "topology_context", columnDefinition = "TEXT")
  private String topologyContext;

  @Column(name = "narrative", columnDefinition = "TEXT")
  private String narrative;

  @Column(name = "suggested_action_type", length = 64)
  private String suggestedActionType;

  @Column(name = "suggested_action_detail", columnDefinition = "TEXT")
  private String suggestedActionDetail;

  @Enumerated(EnumType.STRING)
  @Column(name = "status", nullable = false, length = 16)
  private PerformanceInsightStatus status;

  @Column(name = "time_window_start", nullable = false)
  private Instant timeWindowStart;

  @Column(name = "time_window_end", nullable = false)
  private Instant timeWindowEnd;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  @Column(name = "last_seen_at")
  private Instant lastSeenAt;

  @Version
  @Column(name = "version", nullable = false)
  private long version;

  protected PerformanceInsightEntity() {}

  public static Optional<PerformanceInsightEntity> createIfJustified(
      UUID environmentId,
      UUID providerConfigId,
      String elementId,
      String processKey,
      SignalSnapshot snapshot,
      List<CorrelatedChange> changes,
      double minCorrelationScore) {
    if (!snapshot.isCoherent()) return Optional.empty();

    Optional<CorrelatedChange> best =
        changes.stream()
            .filter(c -> c.correlationScore() >= minCorrelationScore)
            .max(Comparator.comparingDouble(CorrelatedChange::correlationScore));
    if (best.isEmpty()) return Optional.empty();

    DiagnosisType diagnosis = DiagnosisType.determine(snapshot, changes);
    if (diagnosis.isSuppressed()) return Optional.empty();

    PerformanceInsightEntity entity = new PerformanceInsightEntity();
    entity.id = UUID.randomUUID();
    entity.environmentId = environmentId;
    entity.providerConfigId = providerConfigId;
    entity.elementId = elementId;
    entity.processKey = processKey;
    entity.diagnosisType = diagnosis;
    entity.dedupKey =
        computeDedupKey(elementId, best.get().changeEventId(), snapshot.timeWindowStart());
    entity.signalBreakdown = snapshot.toBreakdownJson();
    entity.topologyContext = buildTopologyContext(changes);
    entity.suggestedActionType = determineSuggestedAction(diagnosis);
    entity.suggestedActionDetail = determineSuggestedActionDetail(diagnosis, best.get());
    entity.status = PerformanceInsightStatus.NEW;
    entity.timeWindowStart = snapshot.timeWindowStart();
    entity.timeWindowEnd = snapshot.timeWindowEnd();
    entity.createdAt = Instant.now();
    entity.updatedAt = entity.createdAt;
    entity.lastSeenAt = entity.createdAt;
    return Optional.of(entity);
  }

  /** Tạo trend insight — không yêu cầu isCoherent, chỉ cần trend % vượt threshold. */
  public static PerformanceInsightEntity createTrendJustified(
      UUID environmentId,
      UUID providerConfigId,
      String elementId,
      String processKey,
      SignalSnapshot snapshot,
      double pctChange,
      List<CorrelatedChange> changes) {

    PerformanceInsightEntity entity = new PerformanceInsightEntity();
    entity.id = UUID.randomUUID();
    entity.environmentId = environmentId;
    entity.providerConfigId = providerConfigId;
    entity.elementId = elementId;
    entity.processKey = processKey;
    entity.diagnosisType = DiagnosisType.DEGRADING_TREND;
    entity.dedupKey =
        "trend:"
            + elementId
            + ":"
            + (snapshot.timeWindowStart() == null
                ? "unknown"
                : snapshot
                    .timeWindowStart()
                    .atZone(java.time.ZoneOffset.UTC)
                    .toLocalDate()
                    .toString());
    entity.signalBreakdown = snapshot.toBreakdownJson();
    entity.topologyContext = buildTopologyContextFromChanges(changes);
    entity.suggestedActionType = "INVESTIGATE_TREND";
    entity.suggestedActionDetail =
        String.format(
            "Latency p95 tăng %.1f%% so với tuần trước. Kiểm tra thay đổi gần đây (deploy, config, "
                + "worker version) hoặc capacity.",
            pctChange);
    entity.status = PerformanceInsightStatus.NEW;
    entity.timeWindowStart = snapshot.timeWindowStart();
    entity.timeWindowEnd = snapshot.timeWindowEnd();
    entity.createdAt = Instant.now();
    entity.updatedAt = entity.createdAt;
    entity.lastSeenAt = entity.createdAt;
    return entity;
  }

  /** Tạo static insight (không có snapshot, không có correlation). */
  public static PerformanceInsightEntity createStaticJustified(
      UUID environmentId,
      UUID providerConfigId,
      String elementId,
      String processKey,
      DiagnosisType diagnosis,
      String dedupKey,
      String detail) {

    PerformanceInsightEntity entity = new PerformanceInsightEntity();
    entity.id = UUID.randomUUID();
    entity.environmentId = environmentId;
    entity.providerConfigId = providerConfigId;
    entity.elementId = elementId;
    entity.processKey = processKey;
    entity.diagnosisType = diagnosis;
    entity.dedupKey = dedupKey;
    entity.signalBreakdown = "{}";
    entity.topologyContext = "";
    entity.suggestedActionType =
        switch (diagnosis) {
          case IDLE_WORKER -> "REVIEW_IDLE_WORKER";
          case UNUSED_ELEMENT -> "REVIEW_UNUSED_ELEMENT";
          default -> "INVESTIGATE";
        };
    entity.suggestedActionDetail = detail;
    entity.status = PerformanceInsightStatus.NEW;
    entity.timeWindowStart = Instant.now().minus(java.time.Duration.ofDays(1));
    entity.timeWindowEnd = Instant.now();
    entity.createdAt = Instant.now();
    entity.updatedAt = entity.createdAt;
    entity.lastSeenAt = entity.createdAt;
    return entity;
  }

  private static String buildTopologyContextFromChanges(List<CorrelatedChange> changes) {
    if (changes == null || changes.isEmpty()) return "";
    return changes.stream()
        .map(c ->
            c.changeType()
                + "@"
                + c.timeDeltaMinutes()
                + "min(r="
                + String.format("%.2f", c.correlationScore())
                + ")")
        .collect(Collectors.joining("; "));
  }

  private static String computeDedupKey(String elementId, UUID changeEventId, Instant windowStart) {
    String raw = elementId + "|" + changeEventId + "|" + windowStart.toEpochMilli();
    return UUID.nameUUIDFromBytes(raw.getBytes()).toString();
  }

  private static String buildTopologyContext(List<CorrelatedChange> changes) {
    return changes.stream()
        .map(c ->
            c.changeType()
                + "@"
                + c.timeDeltaMinutes()
                + "min(r="
                + String.format("%.2f", c.correlationScore())
                + ")")
        .collect(Collectors.joining("; "));
  }

  private static String determineSuggestedAction(DiagnosisType diagnosis) {
    return switch (diagnosis) {
      case RESOURCE_CONTENTION -> "INVESTIGATE_WORKER_RESOURCES";
      case LOGIC_REGRESSION -> "ROLLBACK_PROCESS_DEPLOYMENT";
      case CONFIG_MISMATCH -> "ROLLBACK_TOPIC_CONFIG";
      case CAPACITY_SHORTAGE -> "SCALE_WORKERS";
      default -> "INVESTIGATE";
    };
  }

  private static String determineSuggestedActionDetail(
      DiagnosisType diagnosis, CorrelatedChange best) {
    return switch (diagnosis) {
      case RESOURCE_CONTENTION ->
          "Kiểm tra memory/CPU limit của worker version mới trước khi rollback ("
              + best.changeType()
              + ")";
      case LOGIC_REGRESSION ->
          "Rollback process definition deployment gần nhất để xác nhận regression ("
              + best.changeType()
              + ")";
      case CONFIG_MISMATCH -> "Kiểm tra và rollback topic retry config (" + best.changeType() + ")";
      case CAPACITY_SHORTAGE ->
          "Tăng số worker cho topic đang thiếu capacity (" + best.changeType() + ")";
      default -> "Điều tra thủ công";
    };
  }

  public void attachNarrative(String narrative) {
    this.narrative = narrative;
    this.updatedAt = Instant.now();
  }

  public void acknowledge() {
    transitionTo(PerformanceInsightStatus.ACKNOWLEDGED);
  }

  public void dismiss() {
    transitionTo(PerformanceInsightStatus.DISMISSED);
  }

  public void markActioned() {
    transitionTo(PerformanceInsightStatus.ACTIONED);
  }

  public void markFalseAlarm() {
    transitionTo(PerformanceInsightStatus.FALSE_ALARM);
  }

  private void transitionTo(PerformanceInsightStatus target) {
    if (this.status == target) return;
    this.status = target;
    this.updatedAt = Instant.now();
  }

  public void refreshSignal(SignalSnapshot newSnapshot) {
    this.signalBreakdown = newSnapshot.toBreakdownJson();
    this.lastSeenAt = Instant.now();
    this.updatedAt = this.lastSeenAt;
  }

  public UUID getId() {
    return id;
  }

  public UUID getEnvironmentId() {
    return environmentId;
  }

  public UUID getProviderConfigId() {
    return providerConfigId;
  }

  public String getElementId() {
    return elementId;
  }

  public String getProcessKey() {
    return processKey;
  }

  public DiagnosisType getDiagnosisType() {
    return diagnosisType;
  }

  public String getDedupKey() {
    return dedupKey;
  }

  public String getSignalBreakdown() {
    return signalBreakdown;
  }

  public String getTopologyContext() {
    return topologyContext;
  }

  public String getNarrative() {
    return narrative;
  }

  public String getSuggestedActionType() {
    return suggestedActionType;
  }

  public String getSuggestedActionDetail() {
    return suggestedActionDetail;
  }

  public PerformanceInsightStatus getStatus() {
    return status;
  }

  public Instant getTimeWindowStart() {
    return timeWindowStart;
  }

  public Instant getTimeWindowEnd() {
    return timeWindowEnd;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }

  public Instant getLastSeenAt() {
    return lastSeenAt;
  }
}
