package com.reportplatform.core.job.scheduler;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import com.reportplatform.core.job.repository.ReportJobRepository;
import com.reportplatform.core.job.repository.RetryAttemptRepository;

@Component
@Slf4j
@RequiredArgsConstructor
public class JobRetryScheduler {

    private final ReportJobRepository reportJobRepository;
    private final RetryAttemptRepository retryAttemptRepository;
    // private final DataResolutionService dataResolutionService;
    // private final RenderService renderService;

    /*
     * FUNCTION: JobRetryScheduler.pollAwaitingRetry() [fixedDelay=5000ms]
     * 
     * STEPS:
     * 1. Fetch page of jobs where status=AWAITING_RETRY and updatedAt <= now()
     * (updatedAt used as proxy for nextRetryAt — next retry time was set at
     * transition)
     * 2. For each job: call retryService.executeImmediately(job,
     * lastAttempt.attemptType)
     * 3. Log count processed at DEBUG level
     * 
     * EXCEPTIONS:
     * - Log and swallow per-job exceptions to protect the scheduler loop
     */
    @Scheduled(fixedDelay = 5000)
    @Transactional
    public void pollAwaitingRetry() {
        throw new UnsupportedOperationException("pending");
    }
}
