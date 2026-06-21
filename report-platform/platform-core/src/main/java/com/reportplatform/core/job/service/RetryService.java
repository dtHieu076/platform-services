package com.reportplatform.core.job.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.reportplatform.core.job.entity.ReportJobEntity;
import com.reportplatform.core.job.entity.RetryAttemptEntity;
import com.reportplatform.core.job.repository.DeadLetterRepository;
import com.reportplatform.core.job.repository.ReportJobRepository;
import com.reportplatform.core.job.repository.RetryAttemptRepository;

@Service
@RequiredArgsConstructor
public class RetryService {

    private final ReportJobRepository reportJobRepository;
    private final RetryAttemptRepository retryAttemptRepository;
    private final DeadLetterRepository deadLetterRepository;
    // private final DataResolutionService dataResolutionService;
    // private final RenderService renderService;

    /**
     * FUNCTION: scheduleRetry(ReportJobEntity job, AttemptType type, Exception
     * error)
     * 
     * PRE-CONDITIONS:
     * - job is in RESOLVING_DATA or PROCESSING
     * 
     * STEPS:
     * 1. Count existing retry attempts for this job+type
     * 2. Compute attemptNumber = count + 1
     * 3. If attemptNumber > MAX_ATTEMPTS (default 3):
     * a. Create DeadLetterRecordEntity with status PENDING_REVIEW, failedStep=type,
     * attemptCount
     * b. Save via deadLetterRepository.save()
     * c. Transition job to DEAD_LETTER
     * d. Return (no more retry)
     * 4. Compute nextRetryAt using exponential backoff: now + (2^attemptNumber *
     * 5s), capped at 5 minutes
     * 5. Save RetryAttemptEntity with attemptedAt=now, nextRetryAt, errorCode,
     * errorMessage
     * 6. Transition job to AWAITING_RETRY
     * 
     * POST-CONDITIONS:
     * - RetryAttemptEntity recorded
     * - Job is AWAITING_RETRY or DEAD_LETTER
     * 
     * EXCEPTIONS:
     * - None
     */
    @Transactional
    public void scheduleRetry(ReportJobEntity job, RetryAttemptEntity.AttemptType type, Exception error) {
        throw new UnsupportedOperationException("pending");
    }

    /**
     * FUNCTION: executeImmediately(ReportJobEntity job, AttemptType failedStep)
     * 
     * PRE-CONDITIONS:
     * - job is not null
     * - failedStep indicates which pipeline stage to re-run
     * 
     * STEPS:
     * 1. If failedStep == PULL or PUSH: transition job to RESOLVING_DATA, call
     * dataResolutionService.resolve(job)
     * 2. If failedStep == STORAGE_UPLOAD or WEBHOOK: transition job to RENDERING,
     * call renderService.render(job)
     * 
     * POST-CONDITIONS:
     * - Job re-enters the appropriate pipeline stage
     * 
     * EXCEPTIONS:
     * - None thrown — failures within resolve/render will self-route to
     * retryService
     */
    @Transactional
    public void executeImmediately(ReportJobEntity job, RetryAttemptEntity.AttemptType failedStep) {
        throw new UnsupportedOperationException("pending");
    }
}
