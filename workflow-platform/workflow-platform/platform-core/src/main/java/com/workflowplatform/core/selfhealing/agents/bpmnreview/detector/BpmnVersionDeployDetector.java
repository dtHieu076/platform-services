package com.workflowplatform.core.selfhealing.agents.bpmnreview.detector;

import com.workflowplatform.core.processdefinition.entity.ProcessDefinitionEntity;
import com.workflowplatform.core.processdefinition.entity.ProcessDefinitionVersionEntity;
import com.workflowplatform.core.processdefinition.repository.ProcessDefinitionRepository;
import com.workflowplatform.core.processdefinition.repository.ProcessDefinitionVersionRepository;
import com.workflowplatform.core.selfhealing.core.llm.LlmProviderResolver;
import com.workflowplatform.core.selfhealing.domain.bpmn.entity.BpmnReviewEntity;
import com.workflowplatform.core.selfhealing.domain.bpmn.enums.BpmnReviewStatus;
import com.workflowplatform.core.selfhealing.domain.bpmn.enums.BpmnReviewTrigger;
import com.workflowplatform.core.selfhealing.repository.BpmnReviewRepository;
import com.workflowplatform.core.shared.port.CachePort;
import com.workflowplatform.core.shared.port.ClockPort;
import java.time.Duration;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

@Slf4j
@Component
@RequiredArgsConstructor
public class BpmnVersionDeployDetector {

  private static final String WATERMARK_KEY = "selfhealing:bpmn-review:detector:watermark";
  private static final Duration OVERLAP = Duration.ofMinutes(5);

  /**
   * Dedupe semantics: block re-create nếu version đã có review ở bất kỳ status nào trừ FAILED.
   * COMPLETED phải bị chặn — nếu không, khi watermark cache expire (TTL 24h) detector sẽ re-scan
   * 24h và tạo lại review cho mọi version đã review xong.
   */
  private static final Set<BpmnReviewStatus> BLOCKING_STATUSES =
      EnumSet.of(BpmnReviewStatus.PENDING, BpmnReviewStatus.RUNNING, BpmnReviewStatus.COMPLETED);

  /** Số lần thất bại tối đa trước khi bỏ cuộc — tránh retry storm khi provider config sai. */
  private static final int MAX_REVIEW_ATTEMPTS_PER_VERSION = 3;

  private final ProcessDefinitionVersionRepository versions;
  private final ProcessDefinitionRepository definitions;
  private final BpmnReviewRepository reviews;
  private final LlmProviderResolver providerResolver;
  private final CachePort cache;
  private final ClockPort clock;
  private final TransactionTemplate tx;

  @Value("${platform.selfhealing.bpmn-review.detector.lookback-hours:24}")
  private int lookbackHours;

  @Scheduled(fixedDelayString = "${platform.selfhealing.bpmn-review.detector.poll-ms:30000}")
  public void detect() {
    // Capture now trước query — tránh race: version deploy trong khoảng giữa query
    // và advanceWatermark() sẽ bị miss vĩnh viễn nếu watermark lấy now sau query.
    Instant now = clock.now();
    Instant since = resolveSince(now);

    List<ProcessDefinitionVersionEntity> deployed =
        versions.findByDeployedAtAfterOrderByDeployedAtAsc(since);
    if (deployed.isEmpty()) {
      advanceWatermark(now);
      return;
    }

    Set<UUID> pdIds =
        deployed.stream()
            .map(ProcessDefinitionVersionEntity::getProcessDefinitionId)
            .collect(Collectors.toSet());
    Map<UUID, ProcessDefinitionEntity> defById =
        definitions.findAllById(pdIds).stream()
            .collect(Collectors.toMap(ProcessDefinitionEntity::getId, Function.identity()));

    // Pre-filter: chỉ xét env có LLM provider active — tránh tạo review sẽ fail vô ích.
    Set<UUID> envsWithProvider =
        defById.values().stream()
            .map(ProcessDefinitionEntity::getEnvironmentId)
            .distinct()
            .filter(envId -> providerResolver.findActive(envId).isPresent())
            .collect(Collectors.toSet());

    Instant max = since;
    int created = 0;
    int skippedNoProvider = 0;
    int skippedDuplicate = 0;
    int skippedMaxAttempts = 0;

    for (ProcessDefinitionVersionEntity version : deployed) {
      ProcessDefinitionEntity def = defById.get(version.getProcessDefinitionId());

      if (def == null || !envsWithProvider.contains(def.getEnvironmentId())) {
        skippedNoProvider++;
        max = later(max, version.getDeployedAt());
        continue;
      }

      // Fast-path dedupe: version đã có review ở bất kỳ status "đã/đang xử lý".
      // COMPLETED bắt buộc nằm trong BLOCKING_STATUSES — nếu không, watermark cache
      // expire (TTL 24h) → re-scan 24h → tạo lại review cho mọi version đã review.
      if (reviews.existsByProcessDefinitionVersionIdAndTriggerAndStatusIn(
          version.getId(), BpmnReviewTrigger.AUTO_DEPLOY, BLOCKING_STATUSES)) {
        skippedDuplicate++;
        max = later(max, version.getDeployedAt());
        continue;
      }

      // Chặn retry storm: version đã FAILED >= N lần → không tạo mới nữa.
      // Chỉ đếm trigger AUTO_DEPLOY (manual retry qua API dùng trigger khác).
      long attempts =
          reviews.countByProcessDefinitionVersionIdAndTrigger(
              version.getId(), BpmnReviewTrigger.AUTO_DEPLOY);
      if (attempts >= MAX_REVIEW_ATTEMPTS_PER_VERSION) {
        if (attempts == MAX_REVIEW_ATTEMPTS_PER_VERSION) {
          // Log đúng 1 lần ở ngưỡng — lần sau im lặng để không spam log.
          log.warn(
              "bpmn_review_detector_max_attempts versionId={} attempts={} — bỏ qua",
              version.getId(),
              attempts);
        }
        skippedMaxAttempts++;
        max = later(max, version.getDeployedAt());
        continue;
      }

      if (tryCreate(def, version)) created++;
      max = later(max, version.getDeployedAt());
    }

    advanceWatermark(max);
    log.info(
        "bpmn_review_detector scanned={} created={} skipped_no_provider={} "
            + "skipped_duplicate={} skipped_max_attempts={} since={} watermark={}",
        deployed.size(),
        created,
        skippedNoProvider,
        skippedDuplicate,
        skippedMaxAttempts,
        since,
        max);
  }

  private boolean tryCreate(ProcessDefinitionEntity def, ProcessDefinitionVersionEntity version) {
    try {
      tx.executeWithoutResult(status ->
          reviews.save(
              BpmnReviewEntity.createPending(
                  def.getEnvironmentId(),
                  def.getId(),
                  version.getId(),
                  version.getVersionNumber(),
                  BpmnReviewTrigger.AUTO_DEPLOY,
                  clock.now())));
      return true;
    } catch (DataIntegrityViolationException ex) {
      // Kỳ vọng: partial unique index chặn duplicate in-flight (2 instance detect
      // cùng lúc). Nếu constraint KHÁC vi phạm (vd NOT NULL trên cột mới thêm), log
      // giúp không mất dấu khi debug "không có review nào được tạo".
      log.debug(
          "bpmn_review_detector_dedup_hit versionId={} cause={}",
          version.getId(),
          ex.getMostSpecificCause().getMessage());
      return false;
    } catch (RuntimeException ex) {
      log.warn(
          "bpmn_review_detector_create_failed versionId={} error={}",
          version.getId(),
          ex.getMessage());
      return false;
    }
  }

  private Instant resolveSince(Instant now) {
    return cache
        .get(WATERMARK_KEY, String.class)
        .map(Instant::parse)
        .map(t -> t.minus(OVERLAP))
        .orElseGet(() -> now.minus(Duration.ofHours(lookbackHours)));
  }

  private void advanceWatermark(Instant ts) {
    cache.put(WATERMARK_KEY, ts.toString(), Duration.ofHours(24));
  }

  private static Instant later(Instant a, Instant b) {
    if (b == null) return a;
    return b.isAfter(a) ? b : a;
  }
}
