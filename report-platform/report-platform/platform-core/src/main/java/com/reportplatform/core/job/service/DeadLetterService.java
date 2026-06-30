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

        @Transactional(readOnly = true)
        public PageResponse<DeadLetterSummaryResponse> listDeadLetters(DeadLetterRecordEntity.DeadLetterStatus status,
                        int page, int pageSize) {

                Pageable pageable = PageRequest.of(page, pageSize, Sort.by(Sort.Direction.DESC, "createdAt"));

                // Step 1: Query dead letter page
                Page<DeadLetterRecordEntity> result = status == null
                                ? deadLetterRepository.findAll(pageable)
                                : deadLetterRepository.findByStatus(status, pageable);

                // Step 2: Return summary list
                Page<DeadLetterSummaryResponse> mapped = result.map(this::toSummary);

                return PageResponse.<DeadLetterSummaryResponse>builder()
                                .items(mapped.getContent())
                                .page(mapped.getNumber())
                                .pageSize(mapped.getSize())
                                .totalItems(mapped.getTotalElements())
                                .build();
        }

        @Transactional
        public RetryDeadLetterResponse retryDeadLetter(UUID dlqId) {
                // Step 1: Retrieve dead letter record
                DeadLetterRecordEntity deadLetter = deadLetterRepository.findById(dlqId)
                                .orElseThrow(() -> new BusinessException(
                                                "DLQ_001",
                                                "Dead letter record not found: " + dlqId,
                                                HttpStatus.NOT_FOUND));

                // Step 2: Check review state
                if (deadLetter.getStatus() != DeadLetterRecordEntity.DeadLetterStatus.PENDING_REVIEW) {
                        throw new BusinessException(
                                        "DLQ_002",
                                        "Dead letter record already resolved: " + dlqId,
                                        HttpStatus.CONFLICT);
                }

                ReportJobEntity job = deadLetter.getJob();

                // Step 3: Reset attempt counters
                retryAttemptRepository.resetCounter(job.getId(), deadLetter.getFailedStep());

                // Step 4: Update dead letter status
                deadLetter.setStatus(DeadLetterRecordEntity.DeadLetterStatus.RETRIED);
                deadLetter.setResolvedAt(Instant.now());
                deadLetterRepository.save(deadLetter);

                // Step 5: Transition job state
                jobService.transitionStatus(job, ReportJobEntity.JobStatus.AWAITING_RETRY,
                                JobStatusHistoryEntity.ActorType.ADMIN, "Manual retry from dead letter queue");

                // Step 6: Trigger immediate re-execution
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

        @Transactional
        public DiscardDeadLetterResponse discardDeadLetter(UUID dlqId, String discardReason) {
                // Step 1: Retrieve dead letter record
                DeadLetterRecordEntity deadLetter = deadLetterRepository.findById(dlqId)
                                .orElseThrow(() -> new BusinessException(
                                                "DLQ_003",
                                                "Dead letter record not found: " + dlqId,
                                                HttpStatus.NOT_FOUND));

                // Step 2: Check review state
                if (deadLetter.getStatus() != DeadLetterRecordEntity.DeadLetterStatus.PENDING_REVIEW) {
                        throw new BusinessException(
                                        "DLQ_003",
                                        "Dead letter record already resolved: " + dlqId,
                                        HttpStatus.CONFLICT);
                }

                // Step 3: Fail the associated job
                ReportJobEntity job = deadLetter.getJob();

                jobService.transitionStatus(job, ReportJobEntity.JobStatus.FAILED,
                                JobStatusHistoryEntity.ActorType.ADMIN, discardReason);

                // Step 4: Discard dead letter record
                deadLetter.setStatus(DeadLetterRecordEntity.DeadLetterStatus.DISCARDED);
                deadLetter.setDiscardReason(discardReason);
                deadLetter.setResolvedAt(Instant.now());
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