package com.workflowplatform.core.backgroundjob.worker;

import com.workflowplatform.core.backgroundjob.dto.BackgroundJobContracts.BackgroundJobWorkerResultResponse;
import com.workflowplatform.core.backgroundjob.dto.BackgroundJobContracts.ClaimedBackgroundJobResponse;
import com.workflowplatform.core.backgroundjob.entity.enums.BackgroundJobType;
import com.workflowplatform.core.backgroundjob.integration.BackgroundJobExecutor;
import com.workflowplatform.core.backgroundjob.service.BackgroundJobService;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 5 method {@code @Scheduled} độc lập giữ nguyên semantics của 5 worker cũ: mỗi type được poll song
 * song trên scheduler pool. Gộp 5 class cũ vào 1 class — không đổi timing/parallelism.
 */
@Component
public class BackgroundJobWorkerRunner {

  private final BackgroundJobService service;
  private final Map<BackgroundJobType, BackgroundJobExecutor> executors;

  public BackgroundJobWorkerRunner(
      BackgroundJobService service, List<BackgroundJobExecutor> executorBeans) {
    this.service = service;
    this.executors =
        executorBeans.stream()
            .collect(
                Collectors.toUnmodifiableMap(
                    BackgroundJobExecutor::supportedType, Function.identity()));
  }

  @Scheduled(fixedDelayString = "${platform.background-jobs.poll-delay-ms:5000}")
  public void pollBulkRetry() {
    poll(BackgroundJobType.BULK_RETRY);
  }

  @Scheduled(fixedDelayString = "${platform.background-jobs.poll-delay-ms:5000}")
  public void pollBulkTerminate() {
    poll(BackgroundJobType.BULK_TERMINATE);
  }

  @Scheduled(fixedDelayString = "${platform.background-jobs.poll-delay-ms:5000}")
  public void pollInstanceMigrate() {
    poll(BackgroundJobType.INSTANCE_MIGRATE);
  }

  @Scheduled(fixedDelayString = "${platform.background-jobs.poll-delay-ms:5000}")
  public void pollReportExport() {
    poll(BackgroundJobType.REPORT_EXPORT);
  }

  @Scheduled(fixedDelayString = "${platform.background-jobs.poll-delay-ms:5000}")
  public void pollConfigRestore() {
    poll(BackgroundJobType.CONFIG_RESTORE);
  }

  private void poll(BackgroundJobType type) {
    service.claimNext(type).ifPresent(this::process);
  }

  private void process(ClaimedBackgroundJobResponse job) {
    BackgroundJobExecutor executor = executors.get(job.type());
    try {
      BackgroundJobWorkerResultResponse result =
          executor == null ? emptyResult(job) : executor.execute(job.id(), job.payload());
      service.complete(job.id(), result.result(), null);
    } catch (RuntimeException e) {
      service.fail(job.id(), e.getMessage());
    }
  }

  private static BackgroundJobWorkerResultResponse emptyResult(ClaimedBackgroundJobResponse job) {
    return new BackgroundJobWorkerResultResponse(job.id(), 0, 0, Map.of());
  }
}
