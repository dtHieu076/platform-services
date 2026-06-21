package com.reportplatform.core.job.service;

import com.reportplatform.core.auditlog.AuditLogEntity;
import com.reportplatform.core.auditlog.AuditLogService;
import com.reportplatform.core.common.exception.BusinessException;
import com.reportplatform.core.common.response.PageResponse;
import com.reportplatform.core.job.dto.DeadLetterSummaryResponse;
import com.reportplatform.core.job.dto.DiscardDeadLetterResponse;
import com.reportplatform.core.job.dto.RetryDeadLetterResponse;
import com.reportplatform.core.job.entity.DeadLetterRecordEntity;
import com.reportplatform.core.job.entity.JobStatusHistoryEntity;
import com.reportplatform.core.job.entity.ReportJobEntity;
import com.reportplatform.core.job.repository.DeadLetterRepository;
import com.reportplatform.core.job.repository.ReportJobRepository;
import com.reportplatform.core.job.repository.RetryAttemptRepository;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DeadLetterService {

    private final DeadLetterRepository deadLetterRepository;
    private final ReportJobRepository reportJobRepository;
    private final RetryAttemptRepository retryAttemptRepository;
    private final JobService jobService;
    private final RetryService retryService;
    private final AuditLogService auditLogService;

    /**
     * FUNCTION: listDeadLetters(status, page, pageSize)
     *
     * STEPS:
     * 1. Build Pageable ordered by createdAt DESC
     * 2. If status is null: call deadLetterRepository.findAll(pageable)
     * Else: call deadLetterRepository.findByStatus(status, pageable)
     * 3. Map each DeadLetterRecordEntity -> DeadLetterSummaryResponse
     * 4. Wrap in PageResponse and return
     *
     * EXCEPTIONS:
     * - None
     */
    @Transactional(readOnly = true)
    public PageResponse<DeadLetterSummaryResponse> listDeadLetters(DeadLetterRecordEntity.DeadLetterStatus status,
            int page, int pageSize) {

        Pageable pageable = PageRequest.of(page, pageSize, Sort.by(Sort.Direction.DESC, "createdAt"));

        Page<DeadLetterRecordEntity> result = status == null
                ? deadLetterRepository.findAll(pageable)
                : deadLetterRepository.findByStatus(status, pageable);

        Page<DeadLetterSummaryResponse> mapped = result.map(this::toSummary);

        return PageResponse.<DeadLetterSummaryResponse>builder()
                .items(mapped.getContent())
                .page(mapped.getNumber())
                .pageSize(mapped.getSize())
                .totalItems(mapped.getTotalElements())
                .build();
    }

    /**
     * FUNCTION: retryDeadLetter(UUID dlqId)
     *
     * STEPS:
     * 1. Find DeadLetterRecordEntity by dlqId -> if absent, throw
     * BusinessException(DLQ_001, 404)
     * 2. Check status == PENDING_REVIEW -> if not, throw BusinessException(DLQ_002,
     * 409)
     * 3. Reset retry counter: retryAttemptRepository.resetCounter(job.id,
     * deadLetter.failedStep)
     * (delete stale attempts so the next scheduleRetry() starts counting from 1 —
     * without this, the job would bounce straight back to DEAD_LETTER)
     * 4. Mark dead letter status = RETRIED, resolvedAt = now(); save
     * 5. Transition job to AWAITING_RETRY via jobService.transitionStatus()
     * 6. Call retryService.executeImmediately(job, deadLetter.failedStep)
     * 7. Record audit log: action="DLQ_RETRIED", actorType=ADMIN,
     * targetEntityId=job.id
     *
     * EXCEPTIONS:
     * - DLQ_001: Dead letter not found (404 NOT_FOUND)
     * - DLQ_002: Already resolved (409 CONFLICT)
     */
    @Transactional
    public RetryDeadLetterResponse retryDeadLetter(UUID dlqId) {
        DeadLetterRecordEntity deadLetter = deadLetterRepository.findById(dlqId)
                .orElseThrow(() -> new BusinessException(
                        "DLQ_001",
                        "Dead letter record not found: " + dlqId,
                        HttpStatus.NOT_FOUND));

        if (deadLetter.getStatus() != DeadLetterRecordEntity.DeadLetterStatus.PENDING_REVIEW) {
            throw new BusinessException(
                    "DLQ_002",
                    "Dead letter record already resolved: " + dlqId,
                    HttpStatus.CONFLICT);
        }

        ReportJobEntity job = deadLetter.getJob();

        // Reset stale retry attempts for this job+failedStep — otherwise the next
        // scheduleRetry() count would already exceed MAX_ATTEMPTS and bounce the
        // job straight back to DEAD_LETTER.
        retryAttemptRepository.resetCounter(job.getId(), deadLetter.getFailedStep());

        deadLetter.setStatus(DeadLetterRecordEntity.DeadLetterStatus.RETRIED);
        deadLetter.setResolvedAt(Instant.now());
        deadLetterRepository.save(deadLetter);

        jobService.transitionStatus(job, ReportJobEntity.JobStatus.AWAITING_RETRY,
                JobStatusHistoryEntity.ActorType.ADMIN, "Manual retry from dead letter queue");

        retryService.executeImmediately(job, deadLetter.getFailedStep());

        auditLogService.recordSuccess(
                job.getTenant().getId(),
                AuditLogEntity.ActorType.ADMIN,
                null,
                "DLQ_RETRIED",
                "job",
                job.getId());

        return RetryDeadLetterResponse.builder()
                .jobId(job.getId())
                .status(job.getStatus())
                .build();
    }

    /**
     * FUNCTION: discardDeadLetter(UUID dlqId, String discardReason)
     *
     * STEPS:
     * 1. Find DeadLetterRecordEntity by dlqId -> if absent, throw
     * BusinessException(DLQ_003, 404)
     * 2. Check status == PENDING_REVIEW -> if not, throw BusinessException(DLQ_003,
     * 409)
     * 3. Transition job to FAILED via jobService.transitionStatus(job, FAILED,
     * ADMIN, discardReason)
     * 4. Update dead letter: status=DISCARDED, discardReason=reason,
     * resolvedAt=now(); save
     * (resolvedByAdminId intentionally left null — no SecurityContext access to
     * current admin yet; see TODO below)
     * 5. Record audit log: action="DLQ_DISCARDED", actorType=ADMIN,
     * targetEntityId=job.id
     *
     * EXCEPTIONS:
     * - DLQ_003: Not found or already resolved (404 / 409)
     */
    @Transactional
    public DiscardDeadLetterResponse discardDeadLetter(UUID dlqId, String discardReason) {
        DeadLetterRecordEntity deadLetter = deadLetterRepository.findById(dlqId)
                .orElseThrow(() -> new BusinessException(
                        "DLQ_003",
                        "Dead letter record not found: " + dlqId,
                        HttpStatus.NOT_FOUND));

        if (deadLetter.getStatus() != DeadLetterRecordEntity.DeadLetterStatus.PENDING_REVIEW) {
            throw new BusinessException(
                    "DLQ_003",
                    "Dead letter record already resolved: " + dlqId,
                    HttpStatus.CONFLICT);
        }

        ReportJobEntity job = deadLetter.getJob();

        jobService.transitionStatus(job, ReportJobEntity.JobStatus.FAILED,
                JobStatusHistoryEntity.ActorType.ADMIN, discardReason);

        deadLetter.setStatus(DeadLetterRecordEntity.DeadLetterStatus.DISCARDED);
        deadLetter.setDiscardReason(discardReason);
        deadLetter.setResolvedAt(Instant.now());
        // TODO: set resolvedByAdminId from SecurityContext once AdminJwtAuthFilter
        // is implemented (infrastructure/security is currently pending). Left null
        // for now — field exists on the entity but no authenticated-admin lookup
        // mechanism is available yet.
        deadLetter.setResolvedByAdminId(null);
        deadLetterRepository.save(deadLetter);

        auditLogService.recordSuccess(
                job.getTenant().getId(),
                AuditLogEntity.ActorType.ADMIN,
                null,
                "DLQ_DISCARDED",
                "job",
                job.getId());

        return DiscardDeadLetterResponse.builder()
                .jobId(job.getId())
                .status(job.getStatus())
                .build();
    }

    private DeadLetterSummaryResponse toSummary(DeadLetterRecordEntity entity) {
        return DeadLetterSummaryResponse.builder()
                .id(entity.getId())
                .jobId(entity.getJob() != null ? entity.getJob().getId() : null)
                .failedStep(entity.getFailedStep() != null ? entity.getFailedStep().name() : null)
                .attemptCount(entity.getAttemptCount())
                .status(entity.getStatus())
                .createdAt(entity.getCreatedAt())
                .build();
    }
}