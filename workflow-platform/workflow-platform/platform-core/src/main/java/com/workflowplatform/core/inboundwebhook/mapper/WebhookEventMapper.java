package com.workflowplatform.core.inboundwebhook.mapper;

import com.workflowplatform.core.inboundwebhook.dto.response.WebhookEventDetailResponse;
import com.workflowplatform.core.inboundwebhook.dto.response.WebhookEventResponse;
import com.workflowplatform.core.inboundwebhook.entity.WebhookEventEntity;

public final class WebhookEventMapper {

  private WebhookEventMapper() {}

  public static WebhookEventResponse toListItem(WebhookEventEntity entity) {
    if (entity == null) {
      return null;
    }
    return new WebhookEventResponse(
        entity.getId(),
        entity.getEndpointId(),
        entity.getReceivedAt(),
        entity.getHttpMethod(),
        entity.getSourceIp(),
        entity.getStatus(),
        entity.getHttpResponseCode(),
        entity.getTriggeredInstanceId(),
        entity.getProcessingDurationMs(),
        entity.getDedupKey());
  }

  public static WebhookEventDetailResponse toDetail(WebhookEventEntity entity) {
    if (entity == null) {
      return null;
    }
    return new WebhookEventDetailResponse(
        entity.getId(),
        entity.getEndpointId(),
        entity.getReceivedAt(),
        entity.getHttpMethod(),
        entity.getSourceIp(),
        entity.getUserAgent(),
        entity.getHeaders(),
        entity.getRawBody(),
        entity.getBodySizeBytes(),
        entity.getSignatureValid(),
        entity.getSignatureValue(),
        entity.getStatus(),
        entity.getHttpResponseCode(),
        entity.getErrorMessage(),
        entity.getMappedVariables(),
        entity.getTriggeredInstanceId(),
        entity.getTriggeredAt(),
        entity.getProcessingDurationMs(),
        entity.getDedupKey());
  }
}
