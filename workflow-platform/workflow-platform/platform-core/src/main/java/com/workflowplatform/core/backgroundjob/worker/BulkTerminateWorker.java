package com.workflowplatform.core.backgroundjob.worker;

import com.workflowplatform.core.backgroundjob.dto.response.BackgroundJobWorkerResultResponse;
import com.workflowplatform.core.backgroundjob.dto.response.ClaimedBackgroundJobResponse;
import com.workflowplatform.core.backgroundjob.entity.enums.BackgroundJobType;
import com.workflowplatform.core.backgroundjob.integration.ProcessInstanceBulkTerminateExecutorPort;
import com.workflowplatform.core.backgroundjob.service.BackgroundJobLifecycleService;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public final class BulkTerminateWorker implements BackgroundJobWorker {

  private final BackgroundJobLifecycleService lifecycle;
  private final ProcessInstanceBulkTerminateExecutorPort executor;

  @Scheduled(fixedDelayString = "${platform.background-jobs.poll-delay-ms:5000}")
  @Override
  public void poll() {
    Optional<ClaimedBackgroundJobResponse> claimed =
        lifecycle.claimNext(BackgroundJobType.BULK_TERMINATE);

    claimed.ifPresent(
        job -> {
          try {
            BackgroundJobWorkerResultResponse result = executor.execute(job.id(), job.payload());
            lifecycle.complete(job.id(), result.result(), null);
          } catch (RuntimeException e) {
            lifecycle.fail(job.id(), e.getMessage());
          }
        });
  }
}
