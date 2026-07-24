package com.reportplatform.core.job.interfaces.scheduler;

import com.reportplatform.core.job.application.command.RetryJobCommand;
import com.reportplatform.core.job.application.port.in.RetryJobUseCase;
import com.reportplatform.core.job.application.port.out.DeadLetterRepository;
import com.reportplatform.core.job.application.port.out.JobEventPublisher;
import com.reportplatform.core.job.application.port.out.ReportJobRepository;
import com.reportplatform.core.job.domain.model.DeadLetterRecord;
import com.reportplatform.core.job.domain.model.JobId;
import com.reportplatform.core.job.domain.model.JobStatus;
import com.reportplatform.core.job.domain.model.ReportJob;
import com.reportplatform.core.job.infrastructure.persistence.repository.ReportJobSpringDataRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

/**
 * §6 R6 — Scheduler (driving adapter). Quét job FAILED:
 *  - Còn lượt retry → gọi RetryJobUseCase (re-dispatch).
 *  - Hết lượt → chuyển dead-letter (job.deadLetter() + tạo DeadLetterRecord).
 *
 * <p>Dùng ReportJobSpringDataRepository trực tiếp để query FAILED (read technical),
 * chấp nhận vì scheduler thuộc interfaces và cần batch query đặc thù. Việc mutate
 * vẫn qua use case / aggregate + repository port.
 */
@Component
public class JobRetryScheduler {

    private static final Logger log = LoggerFactory.getLogger(JobRetryScheduler.class);
    private static final int BATCH = 100;

    private final ReportJobSpringDataRepository jobJpaRepository;
    private final RetryJobUseCase retryJobUseCase;
    private final ReportJobRepository jobRepository;
    private final DeadLetterRepository deadLetterRepository;
    private final JobEventPublisher publisher;

    public JobRetryScheduler(ReportJobSpringDataRepository jobJpaRepository,
                             RetryJobUseCase retryJobUseCase,
                             ReportJobRepository jobRepository,
                             DeadLetterRepository deadLetterRepository,
                             JobEventPublisher publisher) {
        this.jobJpaRepository = Objects.requireNonNull(jobJpaRepository);
        this.retryJobUseCase = Objects.requireNonNull(retryJobUseCase);
        this.jobRepository = Objects.requireNonNull(jobRepository);
        this.deadLetterRepository = Objects.requireNonNull(deadLetterRepository);
        this.publisher = Objects.requireNonNull(publisher);
    }

    @org.springframework.scheduling.annotation.Scheduled(
            fixedDelayString = "${report-job.retry.fixed-delay-ms:60000}",
            initialDelayString = "${report-job.retry.initial-delay-ms:120000}")
    public void processFailedJobs() {
        List<java.util.UUID> failedIds = jobJpaRepository.findAll(PageRequest.of(0, BATCH))
                .stream()
                .filter(e -> JobStatus.FAILED.name().equals(e.getStatus()))
                .map(e -> e.getId())
                .toList();

        for (java.util.UUID id : failedIds) {
            try {
                handleOne(JobId.of(id));
            } catch (RuntimeException ex) {
                log.warn("Retry scheduler failed for job {}: {}", id, ex.getMessage());
            }
        }
    }

    @Transactional
    protected void handleOne(JobId jobId) {
        ReportJob job = jobRepository.findById(jobId).orElse(null);
        if (job == null || job.status() != JobStatus.FAILED) return;

        if (job.canRetry()) {
            retryJobUseCase.execute(new RetryJobCommand(jobId.value()));
        } else {
            job.deadLetter();
            ReportJob saved = jobRepository.save(job);
            publisher.publishAll(saved.pullDomainEvents());
            DeadLetterRecord record = DeadLetterRecord.create(
                    jobId, saved.tenantId(),
                    saved.lastFailureReason() == null ? "unknown" : saved.lastFailureReason(),
                    saved.attemptsUsed());
            deadLetterRepository.save(record);
            log.info("Job {} moved to dead-letter after {} attempts", jobId, saved.attemptsUsed());
        }
    }
}
