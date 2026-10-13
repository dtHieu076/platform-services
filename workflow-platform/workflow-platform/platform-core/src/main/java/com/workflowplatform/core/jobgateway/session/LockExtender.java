package com.workflowplatform.core.jobgateway.session;

import com.workflowplatform.core.jobgateway.integration.JobTimeoutPort;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Renew lock cho job đang chờ trong {@link PendingJobQueue}.
 *
 * <p>Chạy định kỳ, chỉ renew những job sắp hết hạn lock (còn &lt;= threshold). Tránh gọi gRPC không
 * cần thiết cho job mới vào queue.
 *
 * <p><b>Nguyên tắc:</b> Lock là lease. Job trong queue chưa được xử lý → phải giữ lock bằng cách
 * renew trước khi hết hạn. Nếu không renew, Zeebe sẽ redeliver và có thể gây duplicate processing.
 *
 * <p><b>Ví dụ cấu hình:</b> lock timeout ban đầu 5 phút, renew mỗi 60s, renew trước khi còn &lt; 2
 * phút. Vậy mỗi job trong queue sẽ được renew ~3 lần trước khi hết lock.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LockExtender {

  private final PendingJobQueue pendingQueue;
  private final JobTimeoutPort timeoutPort;

  @Value("${platform.zeebe.stream.lock-extend.threshold-ms:120000}")
  private long renewThresholdMs;

  @Value("${platform.zeebe.stream.lock-extend.new-timeout-ms:300000}")
  private long newTimeoutMs;

  @Scheduled(fixedDelayString = "${platform.zeebe.stream.lock-extend.interval-ms:60000}")
  public void renewQueuedJobs() {
    Instant now = Instant.now();
    Map<String, List<PendingJobQueue.QueuedJob>> snapshot = pendingQueue.snapshotAll();

    if (snapshot.isEmpty()) {
      return;
    }

    AtomicInteger scanned = new AtomicInteger();
    AtomicInteger renewed = new AtomicInteger();
    AtomicInteger failed = new AtomicInteger();

    snapshot.forEach(
        (topic, jobs) -> {
          for (PendingJobQueue.QueuedJob queued : jobs) {
            scanned.incrementAndGet();

            Instant deadline = queued.lockDeadline();
            if (deadline == null) {
              continue;
            }

            long remainingMs = Duration.between(now, deadline).toMillis();
            if (remainingMs > renewThresholdMs) {
              // Còn nhiều thời gian — chưa cần renew
              continue;
            }

            try {
              boolean ok =
                  timeoutPort.updateJobTimeout(
                      queued.job().jobKey().value(), Duration.ofMillis(newTimeoutMs));
              if (ok) {
                renewed.incrementAndGet();
              } else {
                failed.incrementAndGet();
              }
            } catch (RuntimeException ex) {
              failed.incrementAndGet();
              log.warn(
                  "lock_extend_failed topic={} jobKey={} error={}",
                  topic,
                  queued.job().jobKey().value(),
                  ex.getMessage());
            }
          }
        });

    if (renewed.get() > 0 || failed.get() > 0) {
      log.info(
          "lock_extend_cycle scanned={} renewed={} failed={} queueTotal={}",
          scanned.get(),
          renewed.get(),
          failed.get(),
          pendingQueue.totalSize());
    }
  }
}
