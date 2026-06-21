package com.reportplatform.core.job;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RetryService {

    private final JobRepository jobRepository;
    private final RetryAttemptRepository retryAttemptRepository;
    private final DeadLetterRepository deadLetterRepository;
    // private final DataResolutionService dataResolutionService;
    // private final RenderService renderService;

    /**
     * PRE-CONDITIONS:
     * - Job is in RESOLVING_DATA or PROCESSING state
     * - Error is transient (timeout, 5xx)
     *
     * STEP 1: Record retry attempt
     * STEP 2: Calculate next retry time (backoff algorithm)
     * STEP 3: If max attempts exceeded, move to DEAD_LETTER
     * STEP 4: Else transition to AWAITING_RETRY with next_retry_at
     *
     * POST-CONDITIONS:
     * - Retry attempt is recorded
     * - Job is in AWAITING_RETRY or DEAD_LETTER
     *
     * EXCEPTIONS:
     * - None
     */
    @Transactional
    public void scheduleRetry(ReportJobEntity job, RetryAttemptEntity.AttemptType type, Exception error) {
        throw new UnsupportedOperationException("pending");
    }

    /**
     * STEP 1: Transition job to RESOLVING_DATA or PROCESSING
     * STEP 2: Execute the failed step again
     */
    @Transactional
    public void executeImmediately(ReportJobEntity job, RetryAttemptEntity.AttemptType failedStep) {
        throw new UnsupportedOperationException("pending");
    }
}
