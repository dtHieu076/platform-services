package com.workflowplatform.core.selfhealing.agents.performance.watch;

import com.workflowplatform.core.job.repository.JobProjectionRepository;
import com.workflowplatform.core.jobgateway.session.WorkerSession;
import com.workflowplatform.core.jobgateway.session.WorkerSessionRegistry;
import com.workflowplatform.core.processdefinition.entity.ProcessDefinitionEntity;
import com.workflowplatform.core.processdefinition.entity.ProcessTopicReferenceEntity;
import com.workflowplatform.core.processdefinition.repository.ProcessDefinitionRepository;
import com.workflowplatform.core.processdefinition.repository.ProcessTopicReferenceRepository;
import com.workflowplatform.core.selfhealing.agents.performance.config.PerformanceWatchProperties;
import com.workflowplatform.core.selfhealing.core.llm.LlmProviderResolver;
import com.workflowplatform.core.selfhealing.domain.performance.entity.PerformanceInsightEntity;
import com.workflowplatform.core.selfhealing.domain.performance.enums.DiagnosisType;
import com.workflowplatform.core.selfhealing.domain.performance.enums.PerformanceInsightStatus;
import com.workflowplatform.core.selfhealing.repository.PerformanceInsightRepository;
import com.workflowplatform.core.shared.port.ClockPort;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Sinh các insight KHÔNG cần baseline — có ngay từ ngày 1.
 *
 * <ul>
 *   <li>IDLE_WORKER: worker online > N ngày nhưng không pick job nào.
 *   <li>UNUSED_ELEMENT: element có BPMN reference nhưng 0 job trong N ngày.
 * </ul>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PerformanceStaticInsightGenerator {

  private final WorkerSessionRegistry workerRegistry;
  private final JobProjectionRepository jobProjections;
  private final ProcessDefinitionRepository processDefinitions;
  private final ProcessTopicReferenceRepository topicReferences;
  private final PerformanceInsightRepository insights;
  private final LlmProviderResolver providerResolver;
  private final PerformanceWatchProperties properties;
  private final ClockPort clock;

  private static final DateTimeFormatter DATE_KEY =
      DateTimeFormatter.ofPattern("yyyyMMdd").withZone(ZoneOffset.UTC);

  @Scheduled(
      fixedDelayString = "${platform.selfhealing.performance.static-poll-interval-ms:1800000}",
      initialDelayString = "${platform.selfhealing.performance.initial-delay-ms:120000}")
  public void runCycle() {
    if (!properties.isStaticInsightsEnabled()) return;
    try {
      Instant now = clock.now();
      int idleWorkers = scanIdleWorkers(now);
      int unusedElements = scanUnusedElements(now);
      log.info(
          "static_insights_cycle idle_workers_created={} unused_elements_created={}",
          idleWorkers,
          unusedElements);
    } catch (RuntimeException ex) {
      log.warn("static_insights_cycle_failed error={}", ex.getMessage(), ex);
    }
  }

  // ── IDLE_WORKER ──────────────────────────────────────────

  private int scanIdleWorkers(Instant now) {
    Instant cutoff = now.minus(Duration.ofDays(properties.getStaticIdleWorkerDays()));
    int created = 0;

    for (WorkerSession ws : workerRegistry.all()) {
      try {
        if (ws.getRegisteredAt() == null || ws.getRegisteredAt().isAfter(cutoff)) continue;
        String workerId = ws.getWorkerId();
        if (workerId == null || workerId.isBlank()) continue;

        UUID envId = ws.getPrincipal() != null ? ws.getPrincipal().environmentId() : null;
        if (envId == null) continue;

        // Có job nào pick bởi worker này trong window không?
        Specification<com.workflowplatform.core.job.entity.JobProjectionEntity> spec =
            (root, cq, cb) ->
                cb.and(
                    cb.equal(root.get("environmentId"), envId),
                    cb.equal(root.get("workerInstanceId"), workerId),
                    cb.or(
                        cb.isNotNull(root.get("activatedAt")),
                        cb.isNotNull(root.get("completedAt")),
                        cb.isNotNull(root.get("failedAt"))));
        boolean hasActivity = jobProjections.count(spec) > 0;
        if (hasActivity) continue;

        String dedupKey = "static:idle_worker:" + workerId + ":" + DATE_KEY.format(now);
        if (alreadyExists(dedupKey)) continue;

        UUID providerId = providerResolver.findActive(envId).map(p -> p.getId()).orElse(null);
        String serviceName =
            ws.getPrincipal() != null && ws.getPrincipal().serviceId() != null
                ? "service:" + ws.getPrincipal().serviceId()
                : "unknown";

        String detail =
            String.format(
                "Worker '%s' đã online hơn %d ngày nhưng không pick job nào. "
                    + "Kiểm tra grant topic hoặc cấu hình worker.",
                workerId, properties.getStaticIdleWorkerDays());

        PerformanceInsightEntity entity =
            PerformanceInsightEntity.createStaticJustified(
                envId,
                providerId,
                "worker:" + workerId,
                serviceName,
                DiagnosisType.IDLE_WORKER,
                dedupKey,
                detail);
        insights.save(entity);
        created++;
      } catch (RuntimeException ex) {
        log.debug(
            "idle_worker_scan_item_failed workerId={} error={}", ws.getWorkerId(), ex.getMessage());
      }
    }
    return created;
  }

  // ── UNUSED_ELEMENT ───────────────────────────────────────

  private int scanUnusedElements(Instant now) {
    Instant cutoff = now.minus(Duration.ofDays(properties.getStaticUnusedElementDays()));
    int created = 0;

    List<ProcessDefinitionEntity> activeDefs =
        processDefinitions.findAll().stream().filter(ProcessDefinitionEntity::isActive).toList();
    if (activeDefs.isEmpty()) return 0;

    for (ProcessDefinitionEntity pd : activeDefs) {
      try {
        List<ProcessTopicReferenceEntity> refs =
            topicReferences.findByProcessDefinitionIdOrderByCreatedAtAsc(pd.getId());
        if (refs.isEmpty()) continue;

        UUID envId = pd.getEnvironmentId();
        UUID providerId = providerResolver.findActive(envId).map(p -> p.getId()).orElse(null);

        Set<String> seenElements = new HashSet<>();
        for (ProcessTopicReferenceEntity ref : refs) {
          String elementId = ref.getElementId();
          if (elementId == null || !seenElements.add(elementId)) continue;

          Specification<com.workflowplatform.core.job.entity.JobProjectionEntity> spec =
              (root, cq, cb) ->
                  cb.and(
                      cb.equal(root.get("processDefinitionId"), pd.getId()),
                      cb.equal(root.get("elementId"), elementId),
                      cb.greaterThan(root.get("createdAt"), cutoff));
          boolean hasRecentJobs = jobProjections.count(spec) > 0;
          if (hasRecentJobs) continue;

          String dedupKey =
              "static:unused_element:" + pd.getId() + ":" + elementId + ":" + DATE_KEY.format(now);
          if (alreadyExists(dedupKey)) continue;

          String detail =
              String.format(
                  "Element '%s' trong process '%s' không có job nào trong %d ngày nhưng BPMN vẫn "
                      + "active. Có thể là dead code hoặc workflow không còn được trigger.",
                  elementId, pd.getName(), properties.getStaticUnusedElementDays());

          PerformanceInsightEntity entity =
              PerformanceInsightEntity.createStaticJustified(
                  envId,
                  providerId,
                  elementId,
                  pd.getBpmnProcessId(),
                  DiagnosisType.UNUSED_ELEMENT,
                  dedupKey,
                  detail);
          insights.save(entity);
          created++;
        }
      } catch (RuntimeException ex) {
        log.debug(
            "unused_element_scan_item_failed processDefinitionId={} error={}",
            pd.getId(),
            ex.getMessage());
      }
    }
    return created;
  }

  private boolean alreadyExists(String dedupKey) {
    Optional<PerformanceInsightEntity> existing =
        insights.findByDedupKeyAndStatusIn(
            dedupKey, List.of(PerformanceInsightStatus.NEW, PerformanceInsightStatus.ACKNOWLEDGED));
    return existing.isPresent();
  }
}
