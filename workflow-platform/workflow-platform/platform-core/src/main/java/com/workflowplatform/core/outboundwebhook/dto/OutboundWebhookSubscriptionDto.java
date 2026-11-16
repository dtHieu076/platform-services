package com.workflowplatform.core.outboundwebhook.dto;

import com.workflowplatform.core.outboundwebhook.entity.OutboundWebhookSubscriptionEntity;
import jakarta.validation.constraints.*;
import java.time.*;
import java.util.*;

public final class OutboundWebhookSubscriptionDto {
  private OutboundWebhookSubscriptionDto() {}

  public record EventTypeOption(Object value, String label) {}

  public record FilterableField(
      String path,
      String name,
      String description,
      String type,
      List<String> operators,
      List<EventTypeOption> options) {}

  public record EventTypeResponse(
      String code,
      String name,
      String description,
      String category,
      String schemaVersion,
      List<FilterableField> filterableFields,
      Map<String, Object> samplePayload) {}

  public record CreateRequest(
      @NotNull UUID endpointId,
      @NotBlank @Size(max = 255) String name,
      @Size(max = 2000) String description,
      @NotEmpty Set<String> eventTypes,
      OutboundWebhookSubscriptionEntity.Filter filter,
      OutboundWebhookSubscriptionEntity.Trigger trigger,
      OutboundWebhookSubscriptionEntity.DeliveryPolicy deliveryPolicy,
      @NotNull UUID ownerTeamId,
      Integer priority,
      Instant startAt,
      Instant endAt) {}

  public record UpdateRequest(
      @NotBlank String name,
      String description,
      @NotEmpty Set<String> eventTypes,
      OutboundWebhookSubscriptionEntity.Filter filter,
      OutboundWebhookSubscriptionEntity.Trigger trigger,
      OutboundWebhookSubscriptionEntity.DeliveryPolicy deliveryPolicy,
      @NotNull UUID ownerTeamId,
      Integer priority,
      Instant startAt,
      Instant endAt) {}

  public record TestMatchRequest(
      String eventType, Map<String, Object> payload, Instant occurredAt) {}

  public record TestMatchResponse(boolean matched) {}

  public record Response(
      UUID id,
      UUID environmentId,
      UUID endpointId,
      String name,
      String description,
      Set<String> eventTypes,
      OutboundWebhookSubscriptionEntity.Filter filter,
      OutboundWebhookSubscriptionEntity.Trigger trigger,
      OutboundWebhookSubscriptionEntity.DeliveryPolicy deliveryPolicy,
      UUID ownerTeamId,
      String status,
      int priority,
      Instant startAt,
      Instant endAt,
      Instant createdAt,
      Instant updatedAt) {
    public static Response from(OutboundWebhookSubscriptionEntity s) {
      return new Response(
          s.getId(),
          s.getEnvironmentId(),
          s.getEndpointId(),
          s.getName(),
          s.getDescription(),
          s.getEventTypes(),
          s.getFilter(),
          s.getTrigger(),
          s.getDeliveryPolicy(),
          s.getOwnerTeamId(),
          s.getStatus().name(),
          s.getPriority(),
          s.getStartAt(),
          s.getEndAt(),
          s.getCreatedAt(),
          s.getUpdatedAt());
    }
  }

  public record PageResponse(List<Response> items, long totalItems, int page, int pageSize) {}
}
