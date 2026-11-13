package com.workflowplatform.core.backgroundjob.mapper;

import com.workflowplatform.core.backgroundjob.dto.BackgroundJobContracts.BackgroundJobDetailsResponse;
import com.workflowplatform.core.backgroundjob.dto.BackgroundJobContracts.BackgroundJobItemResponse;
import com.workflowplatform.core.backgroundjob.dto.BackgroundJobContracts.BackgroundJobReceiptResponse;
import com.workflowplatform.core.backgroundjob.dto.BackgroundJobContracts.BackgroundJobWorkerResultResponse;
import com.workflowplatform.core.backgroundjob.dto.BackgroundJobContracts.ClaimedBackgroundJobResponse;
import com.workflowplatform.core.backgroundjob.entity.BackgroundJobEntity;
import com.workflowplatform.core.backgroundjob.entity.BackgroundJobItemEntity;
import java.util.Map;
import java.util.UUID;

public final class BackgroundJobMapper {

  private BackgroundJobMapper() {}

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

  public static BackgroundJobDetailsResponse toDetails(
      BackgroundJobEntity entity, int matchedCount, int processedCount, double progress) {
    if (entity == null) {
      return null;
    }
    return new BackgroundJobDetailsResponse(
        entity.getId(),
        entity.getJobType(),
        entity.getStatus(),
        matchedCount,
        n(entity.getAffectedCount()),
        n(entity.getFailedCount()),
        progress,
        entity.getErrorMessage(),
        entity.getCreatedAt(),
        entity.getStartedAt(),
        entity.getCompletedAt(),
        entity.getResult());
  }

  private static int n(Integer value) {
    return value == null ? 0 : value;
  }
}
