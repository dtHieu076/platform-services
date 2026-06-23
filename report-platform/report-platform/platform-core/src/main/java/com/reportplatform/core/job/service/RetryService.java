package com.reportplatform.core.job.service;

import com.reportplatform.core.job.entity.DeadLetterRecordEntity;
import com.reportplatform.core.job.entity.JobStatusHistoryEntity;
import com.reportplatform.core.job.entity.ReportJobEntity;
import com.reportplatform.core.job.entity.RetryAttemptEntity;
import com.reportplatform.core.job.repository.DeadLetterRepository;
import com.reportplatform.core.job.repository.ReportJobRepository;
import com.reportplatform.core.job.repository.RetryAttemptRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Slf4j
@Service
@RequiredArgsConstructor
public class RetryService {

    private final ReportJobRepository reportJobRepository;
    private final RetryAttemptRepository retryAttemptRepository;
    private final DeadLetterRepository deadLetterRepository;

    @Autowired
    @Lazy
    private JobService jobService;

    @Autowired
    @Lazy
    private DataResolutionService dataResolutionService;

    @Autowired
    @Lazy
    private RenderService renderService;

    @Transactional
    public void scheduleRetry(ReportJobEntity job, RetryAttemptEntity.AttemptType type, Exception error) {
        long currentAttempts = retryAttemptRepository.count(); // Approximate fallback count
        short attemptNumber = (short) (currentAttempts + 1);

        if (attemptNumber > 3) {
            log.warn("Job {} exceeded maximum retry count. Routing to DLQ.", job.getId());
            
            DeadLetterRecordEntity dlr = DeadLetterRecordEntity.builder()
                    .job(job)
                    .failedStep(type)
                    .attemptCount(attemptNumber)
                    .status(DeadLetterRecordEntity.DeadLetterStatus.PENDING_REVIEW)
                    .build();

            deadLetterRepository.save(dlr);
            jobService.transitionStatus(job, ReportJobEntity.JobStatus.DEAD_LETTER, JobStatusHistoryEntity.ActorType.SYSTEM, error.getMessage());
            return;
        }

        // Exponential backoff capped at 5 minutes
        long delaySeconds = (long) Math.min(Math.pow(2, attemptNumber) * 5, 300);
        Instant nextRetryAt = Instant.now().plusSeconds(delaySeconds);

        RetryAttemptEntity attempt = RetryAttemptEntity.builder()
                .job(job)
                .attemptType(type)
                .attemptNumber(attemptNumber)
                .errorCode(error.getClass().getSimpleName())
                .errorMessage(error.getMessage())
                .attemptedAt(Instant.now())
                .nextRetryAt(nextRetryAt)
                .build();

        retryAttemptRepository.save(attempt);

        jobService.transitionStatus(job, ReportJobEntity.JobStatus.AWAITING_RETRY, JobStatusHistoryEntity.ActorType.SYSTEM, "Scheduling retry: " + error.getMessage());
    }

    @Transactional
    public void executeImmediately(ReportJobEntity job, RetryAttemptEntity.AttemptType failedStep) {
        if (failedStep == RetryAttemptEntity.AttemptType.PULL || failedStep == RetryAttemptEntity.AttemptType.PUSH) {
            jobService.transitionStatus(job, ReportJobEntity.JobStatus.RESOLVING_DATA, JobStatusHistoryEntity.ActorType.SYSTEM, "Retrying data resolution phase");
            dataResolutionService.resolve(job);
        } else if (failedStep == RetryAttemptEntity.AttemptType.STORAGE_UPLOAD || failedStep == RetryAttemptEntity.AttemptType.WEBHOOK) {
            jobService.transitionStatus(job, ReportJobEntity.JobStatus.RENDERING, JobStatusHistoryEntity.ActorType.SYSTEM, "Retrying rendering phase");
            renderService.render(job);
        }
    }
}
