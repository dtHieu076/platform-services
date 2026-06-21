package com.reportplatform.core.job.service;

import com.reportplatform.core.common.exception.BusinessException;
import com.reportplatform.core.consumer.ConsumerRepository;
import com.reportplatform.core.incomingdata.IncomingDataRepository;
import com.reportplatform.core.job.dto.CancelJobResponse;
import com.reportplatform.core.job.dto.DownloadUrlResponse;
import com.reportplatform.core.job.dto.GenerateReportRequest;
import com.reportplatform.core.job.dto.GenerateReportResponse;
import com.reportplatform.core.job.dto.JobStatusResponse;
import com.reportplatform.core.job.dto.JobSummaryResponse;
import com.reportplatform.core.job.entity.JobStatusHistoryEntity;
import com.reportplatform.core.job.entity.ReportJobEntity;
import com.reportplatform.core.job.repository.DeadLetterRepository;
import com.reportplatform.core.job.repository.JobStatusHistoryRepository;
import com.reportplatform.core.job.repository.ReportJobRepository;
import com.reportplatform.core.job.repository.ReportResultRepository;
import com.reportplatform.core.job.repository.RetryAttemptRepository;
import com.reportplatform.core.provider.ProviderRepository;
import com.reportplatform.core.reportdefinition.repository.ReportDefinitionRepository;
import com.reportplatform.core.reportdefinition.repository.ReportDefinitionVersionRepository;
import com.reportplatform.core.tenant.TenantRepository;

import lombok.RequiredArgsConstructor;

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

@Service
@RequiredArgsConstructor
public class JobService {

    private final ReportJobRepository reportJobRepository;
    private final JobStatusHistoryRepository statusHistoryRepository;
    private final ReportResultRepository reportResultRepository;
    private final RetryAttemptRepository retryAttemptRepository;
    private final DeadLetterRepository deadLetterRepository;
    private final ReportDefinitionRepository reportDefinitionRepository;
    private final ReportDefinitionVersionRepository versionRepository;
    private final ProviderRepository providerRepository;
    private final TenantRepository tenantRepository;
    private final ConsumerRepository consumerRepository;
    private final IncomingDataRepository incomingDataRepository;
    // private final QuotaService quotaService;
    // private final ChannelDecisionService channelDecisionService;
    // private final DataResolutionService dataResolutionService;
    // private final RenderService renderService;
    // private final RetryService retryService;
    // private final AuditLogService auditLogService;
    // private final StorageService storageService;

    /**
     * Whitelist các transition hợp lệ cho state machine của ReportJobEntity.
     * Đã chốt theo đề xuất trong logic-contracts.txt (bao gồm các transition
     * mà cancelJob/forceCancelJob/RetryService cần, không chỉ bản tối giản
     * ban đầu trong Javadoc gốc):
     *
     * PENDING -> RESOLVING_DATA, PROCESSING, CANCELLED
     * RESOLVING_DATA -> PROCESSING, AWAITING_RETRY, DEAD_LETTER, CANCEL_REQUESTED,
     * CANCELLED
     * PROCESSING -> RENDERING, AWAITING_RETRY, DEAD_LETTER, CANCEL_REQUESTED
     * RENDERING -> SUCCESS, AWAITING_RETRY, DEAD_LETTER, CANCEL_REQUESTED
     * AWAITING_RETRY -> RESOLVING_DATA, PROCESSING, RENDERING, DEAD_LETTER,
     * CANCELLED
     * CANCEL_REQUESTED -> CANCELLED
     * DEAD_LETTER -> AWAITING_RETRY, FAILED
     *
     * static final, khởi tạo 1 lần (không build lại mỗi lần gọi method) — theo
     * lưu ý hiệu năng trong spec.
     */
    private static final Map<ReportJobEntity.JobStatus, Set<ReportJobEntity.JobStatus>> VALID_TRANSITIONS;

    static {
        Map<ReportJobEntity.JobStatus, Set<ReportJobEntity.JobStatus>> map = new EnumMap<>(
                ReportJobEntity.JobStatus.class);

        map.put(ReportJobEntity.JobStatus.PENDING, EnumSet.of(
                ReportJobEntity.JobStatus.RESOLVING_DATA,
                ReportJobEntity.JobStatus.PROCESSING,
                ReportJobEntity.JobStatus.CANCELLED));

        map.put(ReportJobEntity.JobStatus.RESOLVING_DATA, EnumSet.of(
                ReportJobEntity.JobStatus.PROCESSING,
                ReportJobEntity.JobStatus.AWAITING_RETRY,
                ReportJobEntity.JobStatus.DEAD_LETTER,
                ReportJobEntity.JobStatus.CANCEL_REQUESTED,
                ReportJobEntity.JobStatus.CANCELLED));

        map.put(ReportJobEntity.JobStatus.PROCESSING, EnumSet.of(
                ReportJobEntity.JobStatus.RENDERING,
                ReportJobEntity.JobStatus.AWAITING_RETRY,
                ReportJobEntity.JobStatus.DEAD_LETTER,
                ReportJobEntity.JobStatus.CANCEL_REQUESTED));

        map.put(ReportJobEntity.JobStatus.RENDERING, EnumSet.of(
                ReportJobEntity.JobStatus.SUCCESS,
                ReportJobEntity.JobStatus.AWAITING_RETRY,
                ReportJobEntity.JobStatus.DEAD_LETTER,
                ReportJobEntity.JobStatus.CANCEL_REQUESTED));

        map.put(ReportJobEntity.JobStatus.AWAITING_RETRY, EnumSet.of(
                ReportJobEntity.JobStatus.RESOLVING_DATA,
                ReportJobEntity.JobStatus.PROCESSING,
                ReportJobEntity.JobStatus.RENDERING,
                ReportJobEntity.JobStatus.DEAD_LETTER,
                ReportJobEntity.JobStatus.CANCELLED));

        map.put(ReportJobEntity.JobStatus.CANCEL_REQUESTED, EnumSet.of(
                ReportJobEntity.JobStatus.CANCELLED));

        map.put(ReportJobEntity.JobStatus.DEAD_LETTER, EnumSet.of(
                ReportJobEntity.JobStatus.AWAITING_RETRY,
                ReportJobEntity.JobStatus.FAILED));

        // Terminal states: SUCCESS, FAILED, CANCELLED có Set rỗng (không có transition
        // tiếp theo).
        map.put(ReportJobEntity.JobStatus.SUCCESS, Collections.emptySet());
        map.put(ReportJobEntity.JobStatus.FAILED, Collections.emptySet());
        map.put(ReportJobEntity.JobStatus.CANCELLED, Collections.emptySet());

        VALID_TRANSITIONS = Collections.unmodifiableMap(map);
    }

    private static final Set<ReportJobEntity.JobStatus> TERMINAL_STATUSES = EnumSet.of(
            ReportJobEntity.JobStatus.SUCCESS,
            ReportJobEntity.JobStatus.FAILED,
            ReportJobEntity.JobStatus.CANCELLED);

    /**
     * FUNCTION: generateReport(GenerateReportRequest request)
     * [Complex orchestrator — infra deps comment-out, implement as far as possible]
     * 
     * PRE-CONDITIONS:
     * - Consumer API key is valid and active
     * - Tenant status is ACTIVE
     * - Quota not exceeded
     * - Report definition exists and is active
     * - Cross-tenant permission exists if applicable
     * - Params validate against schema
     *
     * STEPS:
     * 1. Resolve ConsumerRegistrationEntity by apiKeyHash → throw
     * BusinessException(JOB_001, 401)
     * 2. Load TenantEntity; check status == ACTIVE → throw
     * BusinessException(JOB_002, 403)
     * 3. Check quota via quotaService.checkAndIncrement(tenantId) → throw
     * BusinessException(JOB_003, 429)
     * 4. Resolve active ReportDefinitionVersionEntity by reportCode + version →
     * throw BusinessException(JOB_004, 404)
     * 5. If reportDefinition.tenantId != consumer.tenantId: verify sharepermission
     * → throw BusinessException(JOB_005, 403)
     * 6. Validate request.params against version.schemaJson → throw
     * BusinessException(JOB_006, 400)
     * 7. Decide channel: if request.channelRequested == AUTO →
     * channelDecisionService.decide(); else use requested
     * 8. Build and persist ReportJobEntity via createJob()
     * 9. If channel == SYNC: call dataResolutionService.resolve(job) →
     * renderService.render(job) → return 200 with result URL
     * 10. If channel == ASYNC: submit via asyncJobDispatcher.submit(job) → return
     * 202 with statusCheckUrl
     *
     * POST-CONDITIONS:
     * - Job created; either completed (SYNC) or queued (ASYNC)
     *
     * EXCEPTIONS:
     * - JOB_001: Invalid API key (401 UNAUTHORIZED)
     * - JOB_002: Tenant suspended (403 TENANT_SUSPENDED)
     * - JOB_003: Rate limit exceeded (429 RATE_LIMIT_EXCEEDED)
     * - JOB_004: Report definition not found (404 NOT_FOUND)
     * - JOB_005: Cross-tenant access denied (403 FORBIDDEN)
     * - JOB_006: Invalid params (400 INVALID_PARAMS)
     * - JOB_007: Render failed (422 RENDER_FAILED)
     */
    @Transactional
    public GenerateReportResponse generateReport(GenerateReportRequest request) {
        throw new UnsupportedOperationException("pending");
    }

    /**
     * FUNCTION: getJobStatus(UUID reportRequestId)
     * 
     * PRE-CONDITIONS:
     * - Consumer API key is valid
     * - Job exists
     * - Job belongs to the consumer's tenant
     *
     * STEPS:
     * 1. Resolve consumer via apiKey → throw BusinessException(JOB_001, 401)
     * 2. Find job by reportRequestId → throw BusinessException(JOB_008, 404)
     * 3. Verify job.tenant == consumer.tenant → throw BusinessException(JOB_009,
     * 403)
     * 4. If job.status == SUCCESS: fetch ReportResultEntity, regenerate presigned
     * URL if ttlExpiresAt within 5 min
     * 5. If job.status == DEAD_LETTER: include deadLetterRecord info
     * 6. Map to JobStatusResponse and return
     *
     * POST-CONDITIONS:
     * - Job status is returned with all relevant data
     *
     * EXCEPTIONS:
     * - JOB_008: Job not found (404 NOT_FOUND)
     * - JOB_009: Access denied (403 FORBIDDEN)
     */
    public JobStatusResponse getJobStatus(UUID reportRequestId) {
        throw new UnsupportedOperationException("pending");
    }

    /**
     * FUNCTION: cancelJob(UUID reportRequestId)
     * 
     * PRE-CONDITIONS:
     * - Consumer API key is valid
     * - Job exists
     * - Job belongs to consumer's tenant
     * - Job is in cancellable status (PENDING, RESOLVING_DATA, AWAITING_RETRY)
     *
     * STEPS:
     * 1. Resolve consumer via apiKey → throw BusinessException(JOB_001, 401)
     * 2. Find job → throw BusinessException(JOB_008, 404)
     * 3. Verify tenant → throw BusinessException(JOB_009, 403)
     * 4. Check job.status ∈ {PENDING, RESOLVING_DATA, AWAITING_RETRY}
     * → throw BusinessException(JOB_010, 409) if not cancellable
     * 5. If AWAITING_RETRY: cancel nextRetryAt (set to past or delete pending
     * attempt)
     * 6. Transition status to CANCELLED
     * 7. Record audit log: action="JOB_CANCELLED", actorType=CONSUMER
     *
     * POST-CONDITIONS:
     * - Job status is CANCELLED
     * - Status history entry is recorded
     *
     * EXCEPTIONS:
     * - JOB_010: Job not cancellable (409 JOB_NOT_CANCELLABLE)
     */
    @Transactional
    public CancelJobResponse cancelJob(UUID reportRequestId) {
        throw new UnsupportedOperationException("pending");
    }

    /**
     * FUNCTION: refreshDownloadUrl(UUID reportRequestId)
     * 
     * PRE-CONDITIONS:
     * - Consumer API key is valid
     * - Job exists
     * - Job belongs to consumer's tenant
     * - Job status is SUCCESS
     * - Result exists and is not expired
     *
     * STEPS:
     * 1. Resolve consumer via apiKey → throw BusinessException(JOB_001, 401)
     * 2. Find job → throw BusinessException(JOB_008, 404)
     * 3. Verify tenant → throw BusinessException(JOB_009, 403)
     * 4. Check job.status == SUCCESS → throw BusinessException(JOB_011, 409)
     * 5. Fetch ReportResultEntity by jobId; check result.status == AVAILABLE and
     * ttlExpiresAt > now()
     * → throw BusinessException(JOB_012, 410) if expired
     * 6. Generate presigned URL (15 min TTL) via
     * storageService.generatePresignedUrl(result.storageKey, 15min)
     * 7. Return DownloadUrlResponse{downloadUrl, expiresAt=now+15min}
     *
     * POST-CONDITIONS:
     * - New presigned URL is generated
     *
     * EXCEPTIONS:
     * - JOB_011: Result not ready (409 RESULT_NOT_READY)
     * - JOB_012: Result expired (410 RESULT_EXPIRED)
     */
    public DownloadUrlResponse refreshDownloadUrl(UUID reportRequestId) {
        throw new UnsupportedOperationException("pending");
    }

    /**
     * FUNCTION: forceCancelJob(UUID jobId, String reason)
     * 
     * PRE-CONDITIONS:
     * - Admin user has SUPER_ADMIN role
     * - Job exists
     * - Job is not in terminal status
     *
     * STEPS:
     * 1. Find job → throw BusinessException(JOB_013, 404) if absent
     * 2. Check job.status not in terminal set {SUCCESS, FAILED, CANCELLED}
     * → throw BusinessException(JOB_013, 409 JOB_ALREADY_TERMINAL)
     * 3. If job.status ∈ {PROCESSING, RENDERING}: log warning — infra kill hook
     * (placeholder for future task management)
     * 4. If job.status == AWAITING_RETRY: delete pending retry attempt
     * 5. Transition status to CANCELLED with actorType=ADMIN, reason=reason
     * 6. Record audit log: action="JOB_FORCE_CANCELLED", actorType=ADMIN
     *
     * 
     * POST-CONDITIONS:
     * - Job status is CANCELLED
     * - Active render task is killed
     *
     * EXCEPTIONS:
     * - JOB_013: Job already in terminal status (409 JOB_ALREADY_TERMINAL)
     */
    @Transactional
    public JobSummaryResponse forceCancelJob(UUID jobId, String reason) {
        throw new UnsupportedOperationException("pending");
    }

    /***
     * FUNCTION:
     * 
     * createJob(ReportJobEntity job)
     *
     * STEPS:
     * 1. Set job.status = PENDING
     * 2. Save via reportJobRepository.save(job)
     * 3. Record initial status history: fromStatus=null, toStatus=PENDING,
     * actorType=SYSTEM
     *
     * EXCEPTIONS:
     * - None
     */

    @Transactional
    public ReportJobEntity createJob(ReportJobEntity job) {
        job.setStatus(ReportJobEntity.JobStatus.PENDING);
        ReportJobEntity saved = reportJobRepository.save(job);

        JobStatusHistoryEntity history = JobStatusHistoryEntity.builder()
                .job(saved)
                .fromStatus(null)
                .toStatus(ReportJobEntity.JobStatus.PENDING)
                .actorType(JobStatusHistoryEntity.ActorType.SYSTEM)
                .reason(null)
                .build();
        statusHistoryRepository.save(history);

        return saved;
    }

    /**
     * FUNCTION: transitionStatus(ReportJobEntity job, JobStatus newStatus,
     * ActorType actorType, String reason)
     *
     * STEPS:
     * 1. Validate transition is allowed using VALID_TRANSITIONS whitelist
     * -> if not allowed, throw BusinessException(JOB_015, 409
     * INVALID_STATUS_TRANSITION)
     * 2. Record fromStatus = job.status
     * 3. Set job.status = newStatus
     * 4. If newStatus is terminal (SUCCESS, FAILED, CANCELLED): set job.completedAt
     * = now()
     * 5. If newStatus == PROCESSING and job.startedAt is null: set job.startedAt =
     * now()
     * 6. Save job
     * 7. Persist JobStatusHistoryEntity(job, fromStatus, newStatus, actorType,
     * reason)
     *
     * EXCEPTIONS:
     * - JOB_015: Invalid status transition (409 CONFLICT)
     */
    @Transactional
    public void transitionStatus(ReportJobEntity job, ReportJobEntity.JobStatus newStatus,
            JobStatusHistoryEntity.ActorType actorType, String reason) {

        ReportJobEntity.JobStatus fromStatus = job.getStatus();
        Set<ReportJobEntity.JobStatus> allowedTargets = VALID_TRANSITIONS.getOrDefault(fromStatus,
                Collections.emptySet());

        if (!allowedTargets.contains(newStatus)) {
            throw new BusinessException(
                    "JOB_015",
                    "Invalid status transition: " + fromStatus + " -> " + newStatus,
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
