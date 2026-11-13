package com.workflowplatform.core.backgroundjob.dto;

import com.workflowplatform.core.backgroundjob.entity.enums.BackgroundJobType;
import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public final class BackgroundJobContracts {

  private BackgroundJobContracts() {}

  // ============================================================
  // REQUEST
  // ============================================================

  public record CreateBackgroundJobRequest(String jobType, Map<String, Object> payload) {
    public CreateBackgroundJobRequest {
      payload = payload == null ? Map.of() : Map.copyOf(payload);
    }
  }

  public record CreateBackgroundJobCommand(
      BackgroundJobType jobType, Map<String, Object> payload, UUID createdBy) {
    public CreateBackgroundJobCommand {
      Objects.requireNonNull(jobType, "jobType");
      Objects.requireNonNull(payload, "payload");
      payload = Collections.unmodifiableMap(new LinkedHashMap<>(payload));
    }
  }

  public record AppendBackgroundJobItemRequest(
      UUID jobId, String itemKey, String status, String errorMessage, Instant processedAt) {}

  public record CancelBackgroundJobRequest(String reason) {}

  public record UpdateBackgroundJobProgressRequest(
      UUID jobId, int processedCount, int totalCount) {}

  public record ListBackgroundJobsRequest(
      Integer page,
      Integer pageSize,
      String status,
      String jobType,
      String createdByEmail,
      Instant createdAfter,
      Instant createdBefore,
      String sortBy,
      String sortDir) {

    public static final int DEFAULT_PAGE = 1;
    public static final int DEFAULT_PAGE_SIZE = 20;
    public static final String DEFAULT_SORT_BY = "createdAt";
    public static final String DEFAULT_SORT_DIR = "desc";

    public int safePage() {
      return page == null || page < 1 ? DEFAULT_PAGE : page;
    }

    public int safePageSize() {
      return pageSize == null || pageSize <= 0 ? DEFAULT_PAGE_SIZE : Math.min(pageSize, 100);
    }

    public String safeSortBy() {
      return sortBy == null || sortBy.isBlank() ? DEFAULT_SORT_BY : sortBy;
    }

    public String safeSortDir() {
      return sortDir == null || sortDir.isBlank() ? DEFAULT_SORT_DIR : sortDir;
    }
  }

  // ============================================================
  // RESPONSE
  // ============================================================

  public record BackgroundJobReceiptResponse(UUID jobId, String status) {}

  public record BackgroundJobItemResponse(
      UUID id, String itemKey, String status, String errorMessage, Instant processedAt) {}

  public record BackgroundJobDetailsResponse(
      UUID id,
      String jobType,
      String status,
      int matchedCount,
      int affectedCount,
      int failedCount,
      double progress,
      String errorMessage,
      Instant createdAt,
      Instant startedAt,
      Instant completedAt,
      Map<String, Object> result) {

    public BackgroundJobDetailsResponse {
      result = result == null ? Map.of() : Map.copyOf(result);
    }
  }

  public record BackgroundJobPageResponse(
      List<BackgroundJobDetailsResponse> items, long totalItems, int page, int pageSize) {
    public BackgroundJobPageResponse {
      items = items == null ? List.of() : List.copyOf(items);
    }
  }

  public record BackgroundJobLogResponse(String fileName, byte[] content, String contentType) {}

  public record BackgroundJobWorkerResultResponse(
      UUID jobId, int affectedCount, int failedCount, Map<String, Object> result) {
    public BackgroundJobWorkerResultResponse {
      result = result == null ? Map.of() : Map.copyOf(result);
    }
  }

  /** Response nội bộ trả về cho worker khi claim job thành công — không expose qua HTTP. */
  public record ClaimedBackgroundJobResponse(
      UUID id, BackgroundJobType type, Map<String, Object> payload, UUID createdBy) {
    public ClaimedBackgroundJobResponse {
      payload = Collections.unmodifiableMap(new LinkedHashMap<>(payload));
    }
  }
}
