package com.workflowplatform.core.selfhealing.core.recording;

import com.workflowplatform.core.auditlog.entity.AuditLogEntity;
import com.workflowplatform.core.auditlog.repository.AuditLogRepository;
import com.workflowplatform.core.jobgateway.session.WorkerSession;
import com.workflowplatform.core.jobgateway.session.WorkerSessionRegistry;
import com.workflowplatform.core.processdefinition.entity.ProcessDefinitionEntity;
import com.workflowplatform.core.processdefinition.repository.ProcessDefinitionRepository;
import com.workflowplatform.core.selfhealing.domain.platform.entity.ChangeEventEntity;
import com.workflowplatform.core.selfhealing.domain.platform.enums.ChangeEventType;
import com.workflowplatform.core.selfhealing.repository.ChangeEventRepository;
import com.workflowplatform.core.shared.port.CachePort;
import com.workflowplatform.core.shared.port.ClockPort;
import com.workflowplatform.core.systemconfig.repository.EnvironmentRepository;
import jakarta.persistence.criteria.Predicate;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ChangeEventRecorder {

  private static final String WATERMARK_KEY = "selfhealing:change_event:global_watermark";
  private static final String WORKER_VERSION_KEY_PREFIX =
      "selfhealing:change_event:worker_version:";
  private static final Duration LOOKBACK = Duration.ofMinutes(15);

  private final AuditLogRepository auditLogs;
  private final ChangeEventRepository changeEvents;
  private final EnvironmentRepository environments;
  private final ProcessDefinitionRepository processDefinitions;
  private final WorkerSessionRegistry workerRegistry;
  private final CachePort cache;
  private final ClockPort clock;

  @Value("${platform.selfhealing.recorder.change.poll-interval-ms:30000}")
  private long pollIntervalMs;

  @Scheduled(fixedDelayString = "${platform.selfhealing.recorder.change.poll-interval-ms:30000}")
  public void poll() {
    Instant now = clock.now();
    Instant since =
        cache
            .get(WATERMARK_KEY, String.class)
            .map(Instant::parse)
            .orElseGet(() -> now.minus(LOOKBACK));

    Specification<AuditLogEntity> spec =
        (root, cq, cb) -> {
          List<Predicate> ps = new ArrayList<>();
          ps.add(cb.greaterThan(root.get("createdAt"), since));
          ps.add(
              root.get("action")
                  .in(
                      "process.deploy",
                      "config.update",
                      "topic.config.update",
                      "service.credential_generate",
                      "webhook.rotate_secret"));
          return cb.and(ps.toArray(new Predicate[0]));
        };

    List<AuditLogEntity> rows = auditLogs.findAll(spec);
    Instant max = since;

    for (AuditLogEntity r : rows) {
      try {
        ChangeEventType type = mapAction(r.getAction());
        if (type == null) continue;
        UUID envId = resolveEnvForAudit(r);
        Map<String, Object> diff = buildDiff(r, envId);
        ChangeEventEntity entity =
            ChangeEventEntity.create(
                type,
                r.getResourceId() == null ? "unknown" : r.getResourceId(),
                r.getResourceType(),
                r.getActorUserId(),
                diff,
                r.getCreatedAt() == null ? now : r.getCreatedAt());
        entity.setEnvironmentId(envId);
        changeEvents.save(entity);
        if (r.getCreatedAt() != null && r.getCreatedAt().isAfter(max)) {
          max = r.getCreatedAt();
        }
      } catch (RuntimeException ex) {
        log.warn("change_event_persist_failed id={} error={}", r.getId(), ex.getMessage());
      }
    }
    cache.put(WATERMARK_KEY, max.toString(), Duration.ofHours(24));

    pollWorkerVersions(now);
  }

  private void pollWorkerVersions(Instant now) {
    try {
      for (WorkerSession s : workerRegistry.all()) {
        String workerId = s.getWorkerId();
        if (workerId == null || workerId.isBlank()) continue;
        String currentVersion = s.getSdkVersion();
        if (currentVersion == null || currentVersion.isBlank()) continue;

        String cacheKey = WORKER_VERSION_KEY_PREFIX + workerId;
        String previousVersion = cache.get(cacheKey, String.class).orElse(null);

        if (previousVersion != null && !previousVersion.equals(currentVersion)) {
          UUID envId = s.getPrincipal() != null ? s.getPrincipal().environmentId() : null;
          Map<String, Object> diff = new LinkedHashMap<>();
          diff.put("workerId", workerId);
          diff.put("previousVersion", previousVersion);
          diff.put("newVersion", currentVersion);
          if (envId != null) diff.put("environmentId", envId.toString());

          ChangeEventEntity entity =
              ChangeEventEntity.create(
                  ChangeEventType.WORKER_VERSION_CHANGED, workerId, "WORKER", null, diff, now);
          entity.setEnvironmentId(envId);
          changeEvents.save(entity);
          log.info(
              "worker_version_change_detected worker={} {}->{}",
              workerId,
              previousVersion,
              currentVersion);
        }

        cache.put(cacheKey, currentVersion, Duration.ofDays(7));
      }
    } catch (RuntimeException ex) {
      log.warn("worker_version_poll_failed error={}", ex.getMessage());
    }
  }

  /**
   * Fix bug #1: audit log không lưu env trực tiếp → resolve từ environment_id hoặc fallback từ
   * process definition. Trước đây trả null khiến ChangeEvent luôn có environmentId=null →
   * correlation chết 100%.
   */
  private UUID resolveEnvForAudit(AuditLogEntity r) {
    if (r.getEnvironmentId() != null) return r.getEnvironmentId();
    if ("PROCESS_DEFINITION".equals(r.getResourceType()) && r.getResourceId() != null) {
      try {
        UUID pdId = UUID.fromString(r.getResourceId());
        return processDefinitions
            .findById(pdId)
            .map(ProcessDefinitionEntity::getEnvironmentId)
            .orElse(null);
      } catch (IllegalArgumentException ignored) {
      }
    }
    return null;
  }

  private Map<String, Object> buildDiff(AuditLogEntity r, UUID envId) {
    Map<String, Object> d = new LinkedHashMap<>();
    d.put("action", r.getAction());
    if (r.getResourceType() != null) d.put("resourceType", r.getResourceType());
    if (r.getResourceId() != null) {
      d.put("resourceId", r.getResourceId());
      if ("PROCESS_DEFINITION".equals(r.getResourceType())) {
        d.put("processDefinitionId", r.getResourceId());
      }
      if ("TOPIC".equals(r.getResourceType())) {
        d.put("topicId", r.getResourceId());
      }
    }
    if (envId != null) d.put("environmentId", envId.toString());
    return d;
  }

  private ChangeEventType mapAction(String action) {
    if (action == null) return null;
    return switch (action.toLowerCase(Locale.ROOT)) {
      case "process.deploy" -> ChangeEventType.PROCESS_DEPLOYED;
      case "topic.config.update" -> ChangeEventType.TOPIC_CONFIG_CHANGED;
      case "config.update" -> ChangeEventType.CONFIG_CHANGED;
      case "service.credential_generate", "webhook.rotate_secret" -> ChangeEventType.SECRET_ROTATED;
      default -> null;
    };
  }
}
