package com.workflowplatform.core.backgroundjob.service;

import com.workflowplatform.core.auditlog.dto.request.AppendAuditLogRequest;
import com.workflowplatform.core.auditlog.service.AuditLogWriter;
import com.workflowplatform.core.backgroundjob.dto.BackgroundJobContracts.AppendBackgroundJobItemRequest;
import com.workflowplatform.core.backgroundjob.dto.BackgroundJobContracts.BackgroundJobDetailsResponse;
import com.workflowplatform.core.backgroundjob.dto.BackgroundJobContracts.BackgroundJobItemResponse;
import com.workflowplatform.core.backgroundjob.dto.BackgroundJobContracts.BackgroundJobPageResponse;
import com.workflowplatform.core.backgroundjob.dto.BackgroundJobContracts.BackgroundJobReceiptResponse;
import com.workflowplatform.core.backgroundjob.dto.BackgroundJobContracts.ClaimedBackgroundJobResponse;
import com.workflowplatform.core.backgroundjob.dto.BackgroundJobContracts.CreateBackgroundJobRequest;
import com.workflowplatform.core.backgroundjob.dto.BackgroundJobContracts.ListBackgroundJobsRequest;
import com.workflowplatform.core.backgroundjob.entity.BackgroundJobEntity;
import com.workflowplatform.core.backgroundjob.entity.BackgroundJobItemEntity;
import com.workflowplatform.core.backgroundjob.entity.enums.BackgroundJobStatus;
import com.workflowplatform.core.backgroundjob.entity.enums.BackgroundJobType;
import com.workflowplatform.core.backgroundjob.mapper.BackgroundJobMapper;
import com.workflowplatform.core.backgroundjob.repository.BackgroundJobItemRepository;
import com.workflowplatform.core.backgroundjob.repository.BackgroundJobRepository;
import com.workflowplatform.core.outboundwebhook.service.OutboundWebhookPublisher;
import com.workflowplatform.core.outboundwebhook.service.OutboundWebhookPublisher.OutboundWebhookMessage;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.port.CachePort;
import com.workflowplatform.core.shared.port.ClockPort;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class BackgroundJobService {
  private static final String RESOURCE_TYPE = "background_job";
  private static final String PROGRESS_CACHE_PREFIX = "job:progress:";
  private final BackgroundJobRepository jobs;
  private final BackgroundJobItemRepository items;
  private final AuditLogWriter audit;
  private final CachePort cache;
  private final ClockPort clock;
  private final OutboundWebhookPublisher outboundWebhookPublisher;

  // ============================================================
  // COMMAND
  // ============================================================
  public BackgroundJobReceiptResponse create(CreateBackgroundJobRequest request, UUID actorId) {
    Objects.requireNonNull(request, "request");
    BackgroundJobType type = BackgroundJobType.from(request.jobType());
    BackgroundJobEntity entity =
        BackgroundJobEntity.createQueued(type, request.payload(), actorId, clock.now());
    return BackgroundJobMapper.toReceipt(jobs.save(entity));
  }

  public void cancel(UUID jobId, String reason, String actorEmail) {
    BackgroundJobEntity job = loadJob(jobId);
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

  // ============================================================
  // LIFECYCLE
  // ============================================================
  public Optional<ClaimedBackgroundJobResponse> claimNext(BackgroundJobType type) {
    Objects.requireNonNull(type, "type");
    return jobs.findFirstQueued(type.dbValue())
        .map(job -> {
          job.start(clock.now());
          return BackgroundJobMapper.toClaimed(jobs.save(job));
        });
  }

  public void complete(UUID jobId, Map<String, Object> result, Integer processedCount) {
    BackgroundJobEntity job = loadJob(jobId);
    job.complete(result, processedCount, clock.now());
    jobs.save(job);
    tryPublish(job, "backgroundjob.completed");
  }

  public void fail(UUID jobId, String errorMessage) {
    BackgroundJobEntity job = loadJob(jobId);
    job.fail(errorMessage, clock.now());
    jobs.save(job);
    tryPublish(job, "backgroundjob.failed");
  }

  private void tryPublish(BackgroundJobEntity job, String eventType) {
    UUID environmentId = resolveEnvironmentId(job.getPayload());
    if (environmentId == null) {
      return;
    }
    UUID sourceEventId =
        UUID.nameUUIDFromBytes(
            ("background-job" + "|" + job.getId() + "|" + eventType + "|" + job.getUpdatedAt())
                .getBytes(StandardCharsets.UTF_8));
    Map<String, Object> eventData = buildWebhookEventData(job);
    try {
      outboundWebhookPublisher.publish(
          new OutboundWebhookMessage(
              sourceEventId,
              environmentId,
              eventType,
              "1.0",
              job.getId(),
              null,
              null,
              job.getId().toString(),
              eventData,
              clock.now()));
    } catch (RuntimeException ignored) {
    }
  }

  private UUID resolveEnvironmentId(Map<String, Object> payload) {
    if (payload == null || payload.isEmpty()) {
      return null;
    }
    Object value = payload.get("environmentId");
    if (value instanceof UUID environmentId) {
      return environmentId;
    }
    if (!(value instanceof String text)) {
      return null;
    }
    String normalized = text.trim();
    if (normalized.isEmpty()) {
      return null;
    }
    try {
      return UUID.fromString(normalized);
    } catch (IllegalArgumentException ignored) {
      return null;
    }
  }

  private Map<String, Object> buildWebhookEventData(BackgroundJobEntity job) {
    Map<String, Object> eventData = new java.util.LinkedHashMap<>();
    eventData.put("jobId", job.getId());
    eventData.put("jobType", job.getJobType());
    eventData.put("status", job.getStatus());
    eventData.put("processedCount", n(job.getProcessedCount()));
    eventData.put("errorMessage", job.getErrorMessage());
    eventData.put("createdBy", job.getCreatedBy());
    eventData.put("createdAt", job.getCreatedAt());
    eventData.put("updatedAt", job.getUpdatedAt());
    if (job.getResult() != null) {
      eventData.put("result", job.getResult());
    }
    return Map.copyOf(eventData);
  }

  // ============================================================
  // QUERY
  // ============================================================
  @Transactional(readOnly = true)
  public BackgroundJobDetailsResponse getById(UUID jobId) {
    BackgroundJobEntity entity = loadJob(jobId);
    Map<String, Object> result = entity.getResult();
    int matched = countResult(result, "matchedCount");
    // Fallback này CHỈ có ở getById, KHÔNG có ở list — giữ nguyên hành vi code cũ.
    if (result == null && entity.getPayload().get("instanceIds") instanceof List<?> list) {
      matched = list.size();
    }
    return buildDetails(entity, matched);
  }

  @Transactional(readOnly = true)
  public BackgroundJobPageResponse list(ListBackgroundJobsRequest request) {
    Objects.requireNonNull(request, "request");
    var pageable =
        PageRequest.of(
            request.safePage() - 1,
            request.safePageSize(),
            sort(request.safeSortBy(), request.safeSortDir()));
    var page = jobs.findAll(pageable);
    List<BackgroundJobDetailsResponse> items =
        page.getContent().stream()
            .map(e -> buildDetails(e, countResult(e.getResult(), "matchedCount")))
            .toList();
    return new BackgroundJobPageResponse(
        items, page.getTotalElements(), request.safePage(), request.safePageSize());
  }

  @Transactional(readOnly = true)
  public void writeLogCsv(UUID jobId, OutputStream out) throws IOException {
    if (jobs.findById(jobId).isEmpty()) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "Không tìm thấy tác vụ chạy nền");
    }
    try (BufferedWriter writer =
            new BufferedWriter(new OutputStreamWriter(out, StandardCharsets.UTF_8));
        var stream = items.streamByJobId(jobId)) {
      writer.write("itemId,itemKey,status,errorMessage,processedAt");
      writer.newLine();
      stream.forEach(item -> {
        try {
          String error =
              item.getErrorMessage() == null
                  ? ""
                  : "\"" + item.getErrorMessage().replace("\"", "\"\"") + "\"";
          writer.write(
              String.format(
                  "%s,%s,%s,%s,%s",
                  item.getId(), item.getItemKey(), item.getStatus(), error, item.getProcessedAt()));
          writer.newLine();
        } catch (IOException e) {
          throw new UncheckedIOException(e);
        }
      });
      writer.flush();
    } catch (UncheckedIOException e) {
      throw e.getCause();
    }
  }

  // ============================================================
  // PRIVATE
  // ============================================================
  private BackgroundJobDetailsResponse buildDetails(BackgroundJobEntity entity, int matched) {
    int processed = n(entity.getProcessedCount());
    if (BackgroundJobStatus.RUNNING.equals(entity.statusEnum())) {
      var cached = cache.get(PROGRESS_CACHE_PREFIX + entity.getId(), Long.class);
      if (cached.isPresent()) {
        processed = cached.get().intValue();
      }
    }
    double progress = matched > 0 ? Math.min(100.0, processed * 100.0 / matched) : 0.0;
    return BackgroundJobMapper.toDetails(entity, matched, processed, progress);
  }

  private BackgroundJobEntity loadJob(UUID jobId) {
    return jobs.findById(jobId)
        .orElseThrow(
            () -> BusinessException.of(ErrorCode.VALIDATION_ERROR, "Background job not found"));
  }

  private static int countResult(Map<String, Object> map, String key) {
    return map != null && map.get(key) instanceof Number n ? n.intValue() : 0;
  }

  private static int n(Integer value) {
    return value == null ? 0 : value;
  }

  private static Sort sort(String sortBy, String sortDir) {
    Sort.Direction direction =
        "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
    return Sort.by(direction, sortBy);
  }
}
