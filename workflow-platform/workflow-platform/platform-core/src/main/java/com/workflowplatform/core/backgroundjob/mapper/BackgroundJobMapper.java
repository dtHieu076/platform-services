package com.workflowplatform.core.backgroundjob.mapper;

import com.workflowplatform.core.backgroundjob.dto.response.BackgroundJobDetailsResponse;
import com.workflowplatform.core.backgroundjob.dto.response.BackgroundJobItemResponse;
import com.workflowplatform.core.backgroundjob.dto.response.BackgroundJobReceiptResponse;
import com.workflowplatform.core.backgroundjob.dto.response.BackgroundJobWorkerResultResponse;
import com.workflowplatform.core.backgroundjob.dto.response.ClaimedBackgroundJobResponse;
import com.workflowplatform.core.backgroundjob.entity.BackgroundJobEntity;
import com.workflowplatform.core.backgroundjob.entity.BackgroundJobItemEntity;
import java.util.Map;
import java.util.UUID;

public final class BackgroundJobMapper {

  private BackgroundJobMapper() {}

  // ============================================================
  // BASIC
  // ============================================================

  public static BackgroundJobReceiptResponse toReceipt(BackgroundJobEntity entity) {
    if (entity == null) {
      return null;
    }
    return new BackgroundJobReceiptResponse(entity.getId(), entity.getStatus());
  }

  public static BackgroundJobItemResponse toItem(BackgroundJobItemEntity entity) {
    if (entity == null) {
      return null;
    }
    return new BackgroundJobItemResponse(
        entity.getId(),
        entity.getItemKey(),
        entity.getStatus(),
        entity.getErrorMessage(),
        entity.getProcessedAt());
  }

  public static BackgroundJobWorkerResultResponse toWorkerResult(
      UUID jobId, int affectedCount, int failedCount, Map<String, Object> result) {

    return new BackgroundJobWorkerResultResponse(jobId, affectedCount, failedCount, result);
  }

  public static ClaimedBackgroundJobResponse toClaimed(BackgroundJobEntity entity) {
    if (entity == null) {
      return null;
    }
    return new ClaimedBackgroundJobResponse(
        entity.getId(), entity.typeEnum(), entity.getPayload(), entity.getCreatedBy());
  }

  // ============================================================
  // DETAILS — cần thêm `matchedCount` từ payload nếu result null
  // ============================================================

  public static BackgroundJobDetailsResponse toDetails(
      BackgroundJobEntity entity, int matchedCount, int processedCount, double progress) {

    if (entity == null) {
      return null;
    }

    Map<String, Object> result = entity.getResult();

    int affectedCount = n(entity.getAffectedCount());
    int failedCount = n(entity.getFailedCount());

    return new BackgroundJobDetailsResponse(
        entity.getId(),
        entity.getJobType(),
        entity.getStatus(),
        matchedCount,
        affectedCount,
        failedCount,
        progress,
        entity.getErrorMessage(),
        entity.getCreatedAt(),
        entity.getStartedAt(),
        entity.getCompletedAt(),
        result);
  }

  // ============================================================
  // PRIVATE
  // ============================================================

  private static int n(Integer value) {
    return value == null ? 0 : value;
  }
}
