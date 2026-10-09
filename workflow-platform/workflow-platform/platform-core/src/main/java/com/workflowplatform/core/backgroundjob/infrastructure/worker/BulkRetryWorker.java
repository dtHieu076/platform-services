package com.workflowplatform.core.backgroundjob.infrastructure.worker;

import com.workflowplatform.core.backgroundjob.application.port.in.BackgroundJobLifecycleUseCase;
import com.workflowplatform.core.backgroundjob.application.port.out.IncidentBulkRetryExecutorPort;
import com.workflowplatform.core.backgroundjob.application.result.ClaimedBackgroundJob;
import com.workflowplatform.core.backgroundjob.domain.valueobject.BackgroundJobType;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public final class BulkRetryWorker implements BackgroundJobWorker {

  private final BackgroundJobLifecycleUseCase lifecycle;
  private final IncidentBulkRetryExecutorPort executor;

  @Scheduled(fixedDelayString = "${platform.background-jobs.poll-delay-ms:5000}")
  public void poll() {
    Optional<ClaimedBackgroundJob> claimed = lifecycle.claimNext(BackgroundJobType.BULK_RETRY);
    claimed.ifPresent(job -> executor.execute(job.id(), job.payload()));
  }
}
