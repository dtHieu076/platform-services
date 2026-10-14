package com.workflowplatform.core.inboundwebhook.mapper;

import com.workflowplatform.core.inboundwebhook.dto.response.WebhookEndpointCreatedResponse;
import com.workflowplatform.core.inboundwebhook.dto.response.WebhookEndpointResponse;
import com.workflowplatform.core.inboundwebhook.entity.WebhookEndpointEntity;

public final class WebhookEndpointMapper {

  private WebhookEndpointMapper() {}

  /** Map entity → response. Không chứa checksum key plaintext. */
  public static WebhookEndpointResponse toResponse(WebhookEndpointEntity entity) {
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

  /**
   * Map entity → response "show-once" chứa checksumKey plaintext + public URL.
   * Chỉ dùng khi vừa tạo endpoint hoặc rotate secret.
   */
  public static WebhookEndpointCreatedResponse toCreatedResponse(
      WebhookEndpointEntity entity, String publicBaseUrl, String checksumKeyPlaintext) {

    WebhookEndpointResponse base = toResponse(entity);
    String url = buildPublicUrl(publicBaseUrl, entity);
    return new WebhookEndpointCreatedResponse(base, url, checksumKeyPlaintext, null);
  }

  /** Trả về URL public đầy đủ. */
  public static String buildPublicUrl(String baseUrl, WebhookEndpointEntity entity) {
    String normalizedBase =
        baseUrl == null || baseUrl.isBlank() ? "" : baseUrl.replaceAll("/+$", "");
    return normalizedBase
        + "/api/v1/hooks/"
        + entity.getId()
        + "/"
        + entity.getPathSecret();
  }
}
