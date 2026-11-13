package com.workflowplatform.core.selfhealing.agents.performance.watch;

import com.workflowplatform.core.selfhealing.domain.performance.entity.PerformanceWatchRunEntity;
import com.workflowplatform.core.selfhealing.repository.PerformanceWatchRunRepository;
import com.workflowplatform.core.shared.port.ClockPort;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Ghi run record trong transaction riêng (REQUIRES_NEW) để KHÔNG bị rollback theo main watch cycle.
 * Mỗi cycle tạo 1 row lifecycle: RUNNING → COMPLETED/FAILED.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PerformanceWatchRunRecorder {

  private final PerformanceWatchRunRepository repo;
  private final ClockPort clock;

  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public UUID start() {
    return repo.save(PerformanceWatchRunEntity.start(clock.now())).getId();
  }

  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public void complete(UUID runId, int scanned, int created, int failed) {
    repo.findById(runId)
        .ifPresent(run -> {
          run.complete(clock.now(), scanned, created, failed);
          repo.save(run);
        });
  }

  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public void fail(UUID runId, String error) {
    try {
      repo.findById(runId)
          .ifPresent(run -> {
            run.fail(clock.now(), error);
            repo.save(run);
          });
    } catch (RuntimeException ex) {
      log.warn(
          "performance_watch_run_fail_persist_failed runId={} error={}", runId, ex.getMessage());
    }
  }
}
