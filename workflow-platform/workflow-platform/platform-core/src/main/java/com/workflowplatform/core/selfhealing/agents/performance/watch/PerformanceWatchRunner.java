package com.workflowplatform.core.selfhealing.agents.performance.watch;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PerformanceWatchRunner {

  private static final Logger log = LoggerFactory.getLogger(PerformanceWatchRunner.class);

  private final PerformanceAnomalyWatchService watchService;

  @Scheduled(
      fixedDelayString = "${platform.selfhealing.performance.watch-interval-ms:900000}",
      initialDelayString = "${platform.selfhealing.performance.initial-delay-ms:60000}")
  public void run() {
    try {
      watchService.runWatchCycle();
    } catch (RuntimeException ex) {
      log.error("performance_watch_cycle_crashed error={}", ex.getMessage(), ex);
    }
  }
}
