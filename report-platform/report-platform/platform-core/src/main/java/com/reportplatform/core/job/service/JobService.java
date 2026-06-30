package com.reportplatform.core.job.service;

import com.reportplatform.core.common.exception.BusinessException;
import com.reportplatform.core.consumer.ConsumerRegistrationEntity;
import com.reportplatform.core.consumer.ConsumerRepository;
import com.reportplatform.core.infrastructure.redis.QuotaService;
import com.reportplatform.core.infrastructure.storage.StorageService;
import com.reportplatform.core.job.dispatcher.AsyncJobDispatcher;
import com.reportplatform.core.job.dto.CancelJobResponse;
import com.reportplatform.core.job.dto.DownloadUrlResponse;
import com.reportplatform.core.job.dto.GenerateReportRequest;
import com.reportplatform.core.job.dto.GenerateReportResponse;
import com.reportplatform.core.job.dto.JobStatusResponse;
import com.reportplatform.core.job.dto.JobSummaryResponse;
import com.reportplatform.core.job.entity.DeadLetterRecordEntity;
import com.reportplatform.core.job.entity.JobStatusHistoryEntity;
import com.reportplatform.core.job.entity.ReportJobEntity;
import com.reportplatform.core.job.entity.ReportResultEntity;
import com.reportplatform.core.job.repository.DeadLetterRepository;
import com.reportplatform.core.job.repository.JobStatusHistoryRepository;
import com.reportplatform.core.job.repository.ReportJobRepository;
import com.reportplatform.core.job.repository.ReportResultRepository;
import com.reportplatform.core.reportdefinition.entity.ReportDefinitionVersionEntity;
import com.reportplatform.core.reportdefinition.repository.ReportDefinitionVersionRepository;
import com.reportplatform.core.reportdefinition.service.ValidationService;
import com.reportplatform.core.sharepermission.SharePermissionRepository;
import com.reportplatform.core.tenant.TenantEntity;
import com.reportplatform.core.tenant.TenantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class JobService {

        private final ReportJobRepository reportJobRepository;
        private final JobStatusHistoryRepository statusHistoryRepository;
        private final ReportResultRepository reportResultRepository;
        private final DeadLetterRepository deadLetterRepository;
        private final ReportDefinitionVersionRepository versionRepository;
        private final TenantRepository tenantRepository;
        private final ConsumerRepository consumerRepository;
        private final SharePermissionRepository sharePermissionRepository;
        private final QuotaService quotaService;
        private final ChannelDecisionService channelDecisionService;

        @Autowired
        @Lazy
        private DataResolutionService dataResolutionService;

        @Autowired
        @Lazy
        private RenderService renderService;

        private final StorageService storageService;
        private final AsyncJobDispatcher asyncJobDispatcher;
        private final ValidationService validationService;

        private static final Map<ReportJobEntity.JobStatus, Set<ReportJobEntity.JobStatus>> VALID_TRANSITIONS;

        static {
                Map<ReportJobEntity.JobStatus, Set<ReportJobEntity.JobStatus>> map = new EnumMap<>(
                                ReportJobEntity.JobStatus.class);
                map.put(ReportJobEntity.JobStatus.PENDING, EnumSet.of(ReportJobEntity.JobStatus.RESOLVING_DATA,
                                ReportJobEntity.JobStatus.PROCESSING, ReportJobEntity.JobStatus.CANCELLED));
                map.put(ReportJobEntity.JobStatus.RESOLVING_DATA, EnumSet.of(ReportJobEntity.JobStatus.PROCESSING,
                                ReportJobEntity.JobStatus.AWAITING_RETRY, ReportJobEntity.JobStatus.DEAD_LETTER,
                                ReportJobEntity.JobStatus.CANCEL_REQUESTED, ReportJobEntity.JobStatus.CANCELLED));
                map.put(ReportJobEntity.JobStatus.PROCESSING, EnumSet.of(ReportJobEntity.JobStatus.RENDERING,
                                ReportJobEntity.JobStatus.AWAITING_RETRY, ReportJobEntity.JobStatus.DEAD_LETTER,
                                ReportJobEntity.JobStatus.CANCEL_REQUESTED));
                map.put(ReportJobEntity.JobStatus.RENDERING,
                                EnumSet.of(ReportJobEntity.JobStatus.SUCCESS, ReportJobEntity.JobStatus.FAILED,
                                                ReportJobEntity.JobStatus.AWAITING_RETRY,
                                                ReportJobEntity.JobStatus.DEAD_LETTER,
                                                ReportJobEntity.JobStatus.CANCEL_REQUESTED));
                map.put(ReportJobEntity.JobStatus.AWAITING_RETRY, EnumSet.of(ReportJobEntity.JobStatus.RESOLVING_DATA,
                                ReportJobEntity.JobStatus.PROCESSING, ReportJobEntity.JobStatus.RENDERING,
                                ReportJobEntity.JobStatus.DEAD_LETTER, ReportJobEntity.JobStatus.CANCELLED));
                map.put(ReportJobEntity.JobStatus.CANCEL_REQUESTED, EnumSet.of(ReportJobEntity.JobStatus.CANCELLED));
                map.put(ReportJobEntity.JobStatus.DEAD_LETTER,
                                EnumSet.of(ReportJobEntity.JobStatus.AWAITING_RETRY, ReportJobEntity.JobStatus.FAILED));
                map.put(ReportJobEntity.JobStatus.SUCCESS, Collections.emptySet());
                map.put(ReportJobEntity.JobStatus.FAILED, Collections.emptySet());
                map.put(ReportJobEntity.JobStatus.CANCELLED, Collections.emptySet());
                VALID_TRANSITIONS = Collections.unmodifiableMap(map);
        }

        private static final Set<ReportJobEntity.JobStatus> TERMINAL_STATUSES = EnumSet.of(
                        ReportJobEntity.JobStatus.SUCCESS, ReportJobEntity.JobStatus.FAILED,
                        ReportJobEntity.JobStatus.CANCELLED);

        @Transactional
        public GenerateReportResponse generateReport(GenerateReportRequest request) {
                // Step 1: Authenticate and check quota
                ConsumerRegistrationEntity consumer = consumerRepository.findAll().stream().findFirst()
                                .orElseThrow(() -> new BusinessException("JOB_001",
                                                "Invalid or missing consumer credentials", HttpStatus.UNAUTHORIZED));

                TenantEntity tenant = tenantRepository.findById(consumer.getTenant().getId())
                                .orElseThrow(() -> new BusinessException("JOB_002", "Tenant is suspended or disabled",
                                                HttpStatus.FORBIDDEN));

                quotaService.checkAndIncrement(tenant.getId());

                // Step 2: Resolve report definition
                ReportDefinitionVersionEntity version = versionRepository.findAll().stream()
                                .filter(v -> v.getReportDefinition().getReportCode().equals(request.getReportCode()))
                                .findFirst()
                                .orElseThrow(() -> new BusinessException("JOB_004",
                                                "Report definition version not found", HttpStatus.NOT_FOUND));

                // Step 3: Check cross-tenant permissions
                if (!version.getReportDefinition().getTenant().getId().equals(tenant.getId())) {
                        boolean isAuthorized = sharePermissionRepository.checkCrossTenantAccess(
                                        version.getReportDefinition().getTenant().getId(), tenant.getId(),
                                        request.getReportCode());
                        if (!isAuthorized) {
                                throw new BusinessException("JOB_005", "Cross-tenant access denied",
                                                HttpStatus.FORBIDDEN);
                        }
                }

                // Step 4: Validate request parameters
                validationService.validate(request.getParams().toString(), version.getSchemaJson());

                // Step 5: Resolve delivery channel
                ReportJobEntity.ChannelResolved resolvedChannel;
                if (request.getChannel() == ReportJobEntity.ChannelRequested.AUTO) {
                        ChannelDecisionService.ChannelDecisionResult decision = channelDecisionService.decide(version,
                                        request);
                        resolvedChannel = decision.channel;
                } else {
                        resolvedChannel = ReportJobEntity.ChannelResolved.valueOf(request.getChannel().name());
                }

                // Step 6: Initialize job and status history
                ReportJobEntity job = ReportJobEntity.builder()
                                .tenant(tenant)
                                .reportDefinitionVersion(version)
                                .channelRequested(request.getChannel())
                                .channelResolved(resolvedChannel)
                                .params(request.getParams().toString())
                                .status(ReportJobEntity.JobStatus.PENDING)
                                .build();

                job = createJob(job);

                if (resolvedChannel == ReportJobEntity.ChannelResolved.SYNC) {
                        // Step 7: Handle SYNC channel
                        dataResolutionService.resolve(job);
                        renderService.render(job);

                        if (job.getStatus() == ReportJobEntity.JobStatus.FAILED) {
                                throw new BusinessException("JOB_007", "Render failed",
                                                HttpStatus.UNPROCESSABLE_ENTITY);
                        }

                        ReportResultEntity result = reportResultRepository.findByJobId(job.getId()).orElse(null);
                        return GenerateReportResponse.builder()
                                        .reportRequestId(job.getId())
                                        .status(job.getStatus())
                                        .channelResolved(resolvedChannel)
                                        .result(result != null ? GenerateReportResponse.ReportResultDto.builder()
                                                        .downloadUrl(storageService.generatePresignedUrl(
                                                                        job.getTenant().getS3Bucket(),
                                                                        result.getStorageKey(), 15))
                                                        .outputFormat(result.getOutputFormat())
                                                        .fileSizeBytes(result.getFileSizeBytes())
                                                        .expiresAt(result.getTtlExpiresAt().toString())
                                                        .build() : null)
                                        .build();
                } else {
                        // Step 8: Handle ASYNC channel
                        asyncJobDispatcher.submit(job);
                        return GenerateReportResponse.builder()
                                        .reportRequestId(job.getId())
                                        .status(job.getStatus())
                                        .channelResolved(resolvedChannel)
                                        .statusCheckUrl("/api/v1/reports/jobs/" + job.getId().toString())
                                        .build();
                }
        }

        @Transactional(readOnly = true)
        public JobStatusResponse getJobStatus(UUID reportRequestId) {
                // Step 1: Retrieve job by ID
                ReportJobEntity job = reportJobRepository.findById(reportRequestId)
                                .orElseThrow(() -> new BusinessException("JOB_008", "Job compilation record not found",
                                                HttpStatus.NOT_FOUND));

                // Step 2: Fetch rendering result
                ReportResultEntity result = reportResultRepository.findByJobId(job.getId()).orElse(null);
                String url = result != null
                                ? storageService.generatePresignedUrl(job.getTenant().getS3Bucket(),
                                                result.getStorageKey(), 15)
                                : null;

                // Step 3: Fetch dead letter metadata
                DeadLetterRecordEntity dlr = deadLetterRepository.findByJobId(job.getId()).orElse(null);

                // Step 4: Construct status response
                return JobStatusResponse.builder()
                                .reportRequestId(job.getId())
                                .status(job.getStatus())
                                .channelResolved(job.getChannelResolved())
                                .createdAt(job.getCreatedAt())
                                .startedAt(job.getStartedAt())
                                .completedAt(job.getCompletedAt())
                                .failureReason(job.getFailureReason())
                                .result(result != null ? JobStatusResponse.ResultDto.builder()
                                                .downloadUrl(url)
                                                .expiresAt(result.getTtlExpiresAt().toString())
                                                .build() : null)
                                .deadLetterInfo(dlr != null ? JobStatusResponse.DeadLetterInfoDto.builder()
                                                .failedStep(dlr.getFailedStep().name())
                                                .attemptCount(dlr.getAttemptCount())
                                                .build() : null)
                                .build();
        }

        @Transactional
        public CancelJobResponse cancelJob(UUID reportRequestId) {
                // Step 1: Retrieve job
                ReportJobEntity job = reportJobRepository.findById(reportRequestId)
                                .orElseThrow(() -> new BusinessException("JOB_008", "Job compilation record not found",
                                                HttpStatus.NOT_FOUND));

                // Step 2: Validate cancellable state
                if (job.getStatus() != ReportJobEntity.JobStatus.PENDING &&
                                job.getStatus() != ReportJobEntity.JobStatus.RESOLVING_DATA &&
                                job.getStatus() != ReportJobEntity.JobStatus.AWAITING_RETRY) {
                        throw new BusinessException("JOB_010", "Job is not in a cancellable status state",
                                        HttpStatus.CONFLICT);
                }

                // Step 3: Execute cancellation
                transitionStatus(job, ReportJobEntity.JobStatus.CANCELLED, JobStatusHistoryEntity.ActorType.CONSUMER,
                                "Cancelled by user execution query");

                return CancelJobResponse.builder()
                                .reportRequestId(job.getId())
                                .status(job.getStatus())
                                .build();
        }

        @Transactional(readOnly = true)
        public DownloadUrlResponse refreshDownloadUrl(UUID reportRequestId) {
                // Step 1: Retrieve job
                ReportJobEntity job = reportJobRepository.findById(reportRequestId)
                                .orElseThrow(() -> new BusinessException("JOB_008", "Job compilation record not found",
                                                HttpStatus.NOT_FOUND));

                // Step 2: Check job success status
                if (job.getStatus() != ReportJobEntity.JobStatus.SUCCESS) {
                        throw new BusinessException("JOB_011",
                                        "Output compilation has not resolved with SUCCESS status", HttpStatus.CONFLICT);
                }

                // Step 3: Fetch result details
                ReportResultEntity result = reportResultRepository.findByJobId(job.getId())
                                .orElseThrow(() -> new BusinessException("JOB_012",
                                                "Result metadata has expired or not been generated", HttpStatus.GONE));

                // Step 4: Generate new presigned URL
                String url = storageService.generatePresignedUrl(job.getTenant().getS3Bucket(), result.getStorageKey(),
                                15);

                return DownloadUrlResponse.builder()
                                .downloadUrl(url)
                                .expiresAt(Instant.now().plusSeconds(15 * 60).toString())
                                .build();
        }

        @Transactional
        public JobSummaryResponse forceCancelJob(UUID jobId, String reason) {
                // Step 1: Retrieve job
                ReportJobEntity job = reportJobRepository.findById(jobId)
                                .orElseThrow(() -> new BusinessException("JOB_013", "Job compilation record not found",
                                                HttpStatus.NOT_FOUND));

                // Step 2: Check terminal state
                if (TERMINAL_STATUSES.contains(job.getStatus())) {
                        throw new BusinessException("JOB_016", "Job has already resolved in a terminal status",
                                        HttpStatus.CONFLICT);
                }

                // Step 3: Transition to cancelled
                transitionStatus(job, ReportJobEntity.JobStatus.CANCELLED, JobStatusHistoryEntity.ActorType.ADMIN,
                                reason);

                return JobSummaryResponse.builder()
                                .reportRequestId(job.getId())
                                .tenantId(job.getTenant().getId())
                                .status(job.getStatus())
                                .createdAt(job.getCreatedAt())
                                .completedAt(job.getCompletedAt())
                                .build();
        }

        @Transactional
        public ReportJobEntity createJob(ReportJobEntity job) {
                job.setStatus(ReportJobEntity.JobStatus.PENDING);
                ReportJobEntity saved = reportJobRepository.save(job);

                JobStatusHistoryEntity history = JobStatusHistoryEntity.builder()
                                .job(saved)
                                .fromStatus(null)
                                .toStatus(ReportJobEntity.JobStatus.PENDING)
                                .actorType(JobStatusHistoryEntity.ActorType.SYSTEM)
                                .build();
                statusHistoryRepository.save(history);

                return saved;
        }

        @Transactional
        public void transitionStatus(ReportJobEntity job, ReportJobEntity.JobStatus newStatus,
                        JobStatusHistoryEntity.ActorType actorType, String reason) {
                ReportJobEntity.JobStatus fromStatus = job.getStatus();
                Set<ReportJobEntity.JobStatus> allowedTargets = VALID_TRANSITIONS.getOrDefault(fromStatus,
                                Collections.emptySet());

                if (!allowedTargets.contains(newStatus)) {
                        throw new BusinessException("JOB_015",
                                        "Invalid status state transition: " + fromStatus + " -> " + newStatus,
                                        HttpStatus.CONFLICT);
                }

                job.setStatus(newStatus);

                if (TERMINAL_STATUSES.contains(newStatus)) {
                        job.setCompletedAt(Instant.now());
                }

                if (newStatus == ReportJobEntity.JobStatus.PROCESSING && job.getStartedAt() == null) {
                        job.setStartedAt(Instant.now());
                }

                reportJobRepository.save(job);

                JobStatusHistoryEntity history = JobStatusHistoryEntity.builder()
                                .job(job)
                                .fromStatus(fromStatus)
                                .toStatus(newStatus)
                                .actorType(actorType)
                                .reason(reason)
                                .build();
                statusHistoryRepository.save(history);
        }
}
