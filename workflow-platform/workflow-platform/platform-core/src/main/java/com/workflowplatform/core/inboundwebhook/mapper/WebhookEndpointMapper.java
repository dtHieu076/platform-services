package com.workflowplatform.core.inboundwebhook.mapper;

import com.workflowplatform.core.inboundwebhook.dto.response.WebhookEndpointResponse;
import com.workflowplatform.core.inboundwebhook.entity.WebhookEndpointEntity;

public final class WebhookEndpointMapper {

  private WebhookEndpointMapper() {}

  /** Map entity → response. Không chứa checksum key plaintext. */
  public static WebhookEndpointResponse toResponse(
      WebhookEndpointEntity entity, String publicBaseUrl) {
    if (entity == null) {
      return null;
    }
    return new WebhookEndpointResponse(
        entity.getId(),
        entity.getEnvironmentId(),
        entity.getName(),
        entity.getDescription(),
        entity.getProvider(),
        entity.getPathSecret(),
        buildPublicUrl(publicBaseUrl, entity),
        entity.getChecksumKeyPrefix(),
        entity.getSignatureHeader(),
        entity.getSignatureAlgorithm(),
        entity.getActionType(),
        entity.getTargetProcessKey(),
        entity.getTargetMessageName(),
        entity.getTargetSignalName(),
        entity.getPayloadMapping(),
        entity.getIpAllowlist(),
        entity.getRateLimitPerMin(),
        entity.isEnabled(),
        entity.getOwnerTeamId(),
        entity.getCreatedBy(),
        entity.getCreatedAt(),
        entity.getUpdatedAt(),
        entity.getDisabledAt());
  }

  /** Trả về URL public đầy đủ. */
  public static String buildPublicUrl(String baseUrl, WebhookEndpointEntity entity) {
    String normalizedBase =
        baseUrl == null || baseUrl.isBlank() ? "" : baseUrl.replaceAll("/+$", "");
    return normalizedBase + "/api/v1/hooks/" + entity.getId() + "/" + entity.getPathSecret();
  }
}
