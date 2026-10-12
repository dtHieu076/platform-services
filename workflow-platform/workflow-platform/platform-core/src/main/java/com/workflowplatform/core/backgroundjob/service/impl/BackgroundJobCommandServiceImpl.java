package com.workflowplatform.core.backgroundjob.service.impl;

import com.workflowplatform.core.auditlog.dto.request.AppendAuditLogRequest;
import com.workflowplatform.core.auditlog.service.AuditLogWriter;
import com.workflowplatform.core.backgroundjob.dto.request.AppendBackgroundJobItemRequest;
import com.workflowplatform.core.backgroundjob.dto.request.CreateBackgroundJobRequest;
import com.workflowplatform.core.backgroundjob.dto.response.BackgroundJobItemResponse;
import com.workflowplatform.core.backgroundjob.dto.response.BackgroundJobReceiptResponse;
import com.workflowplatform.core.backgroundjob.entity.BackgroundJobEntity;
import com.workflowplatform.core.backgroundjob.entity.BackgroundJobItemEntity;
import com.workflowplatform.core.backgroundjob.entity.enums.BackgroundJobType;
import com.workflowplatform.core.backgroundjob.mapper.BackgroundJobMapper;
import com.workflowplatform.core.backgroundjob.repository.BackgroundJobItemRepository;
import com.workflowplatform.core.backgroundjob.repository.BackgroundJobRepository;
import com.workflowplatform.core.backgroundjob.service.BackgroundJobCommandService;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.port.ClockPort;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class BackgroundJobCommandServiceImpl implements BackgroundJobCommandService {

  private static final String RESOURCE_TYPE = "background_job";

  private final BackgroundJobRepository jobs;
  private final BackgroundJobItemRepository items;
  private final AuditLogWriter audit;
  private final ClockPort clock;

  // ============================================================
  // 1. CREATE
  // ============================================================

  @Override
  public BackgroundJobReceiptResponse create(CreateBackgroundJobRequest request, UUID actorId) {
    Objects.requireNonNull(request, "request");

    BackgroundJobType type = BackgroundJobType.from(request.jobType());

    BackgroundJobEntity entity =
        BackgroundJobEntity.createQueued(type, request.payload(), actorId, clock.now());

    return BackgroundJobMapper.toReceipt(jobs.save(entity));
  }

  // ============================================================
  // 2. CANCEL
  // ============================================================

  @Override
  public void cancel(UUID jobId, String reason, String actorEmail) {
    BackgroundJobEntity job =
        jobs.findById(jobId)
            .orElseThrow(
                () ->
                    BusinessException.of(
                        ErrorCode.VALIDATION_ERROR, "Không tìm thấy tác vụ chạy nền"));

    // Entity tự throw nếu đã terminal
    job.cancel(clock.now());
    jobs.save(job);

    audit.write(
        AppendAuditLogRequest.forCurrentActorAction(
            null,
            "config.restore_cancel",
            RESOURCE_TYPE,
            jobId.toString(),
            job.getJobType(),
            null,
            Map.of("status", "cancelled"),
            "Manual cancel triggered by user: " + (actorEmail == null ? "unknown" : actorEmail)));
  }

  // ============================================================
  // 3. APPEND ITEM
  // ============================================================

  @Override
  public BackgroundJobItemResponse appendItem(AppendBackgroundJobItemRequest request) {
    Objects.requireNonNull(request, "request");

    BackgroundJobItemEntity saved =
        items.save(
            BackgroundJobItemEntity.create(
                request.jobId(),
                request.itemKey(),
                request.status(),
                request.errorMessage(),
                request.processedAt()));

    return BackgroundJobMapper.toItem(saved);
  }
}
