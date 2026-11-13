package com.workflowplatform.core.selfhealing.agents.incident.recording;

import com.workflowplatform.core.selfhealing.core.config.SelfHealingProperties;
import com.workflowplatform.core.selfhealing.domain.incident.entity.FailureEntity;
import com.workflowplatform.core.selfhealing.repository.FailureRepository;
import com.workflowplatform.core.shared.port.ClockPort;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Scheduler duyệt failure đã resolved gần đây và yêu cầu {@link IncidentPlaybookGenerator} sinh
 * playbook suggestion.
 *
 * <p>Dedup hoàn toàn dựa trên DB (xem {@code existsPendingOrApprovedForScope} trong generator) —
 * restart không bị duplicate, và không còn starvation như phiên bản cũ dùng top-50 oldest theo
 * detectedAt.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CatalogSuggestionWorker {

  private final FailureRepository failures;
  private final IncidentPlaybookGenerator generator;
  private final SelfHealingProperties properties;
  private final ClockPort clock;

  @Scheduled(fixedDelayString = "${platform.selfhealing.suggestion.poll-interval-ms:30000}")
  public void runOnce() {
    if (properties.suggestion() != null
        && Boolean.FALSE.equals(properties.suggestion().enabled())) {
      return;
    }

    int hours =
        properties.suggestion() == null || properties.suggestion().lookbackHours() == null
            ? 24
            : properties.suggestion().lookbackHours();
    Instant since = clock.now().minus(Duration.ofHours(hours));

    List<FailureEntity> candidates = failures.findRecentlyResolved(since, PageRequest.of(0, 50));
    if (candidates.isEmpty()) return;

    int generated = 0, skipped = 0, failed = 0;
    for (FailureEntity f : candidates) {
      try {
        Optional<UUID> id = generator.generateFor(f);
        if (id.isPresent()) generated++;
        else skipped++;
      } catch (RuntimeException ex) {
        log.warn("suggestion_worker_item_failed failureId={} error={}", f.getId(), ex.getMessage());
        failed++;
      }
    }
    log.info(
        "catalog_suggestion_cycle candidates={} generated={} skipped={} failed={}",
        candidates.size(),
        generated,
        skipped,
        failed);
  }
}
