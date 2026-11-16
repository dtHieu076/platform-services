package com.workflowplatform.core.outboundwebhook.service;

import com.workflowplatform.core.outboundwebhook.dto.*;
import com.workflowplatform.core.shared.security.ActorPrincipal;
import java.time.*;
import java.util.*;

public interface OutboundWebhookQueryService {
  OutboundWebhookEndpointDto.PageResponse listEndpoints(
      UUID env, int page, int size, String search, String status, ActorPrincipal actor);

  OutboundWebhookEndpointDto.Response getEndpoint(UUID env, UUID id, ActorPrincipal actor);

  OutboundWebhookSubscriptionDto.PageResponse listSubscriptions(
      UUID env, int page, int size, UUID endpointId, String status, ActorPrincipal actor);

  OutboundWebhookSubscriptionDto.Response getSubscription(UUID env, UUID id, ActorPrincipal actor);

  OutboundWebhookDeliveryDto.PageResponse<OutboundWebhookDeliveryDto.AttemptResponse> listAttempts(
      UUID env,
      UUID endpointId,
      int page,
      int size,
      Instant from,
      Instant to,
      ActorPrincipal actor);

  OutboundWebhookDeliveryDto.PageResponse<OutboundWebhookDeliveryDto.DeadLetterResponse>
      listDeadLetters(UUID env, UUID endpointId, int page, int size, ActorPrincipal actor);

  OutboundWebhookDeliveryDto.Metrics metrics(UUID env, UUID endpointId, ActorPrincipal actor);

  OutboundWebhookDeliveryDto.Overview overview(UUID env, ActorPrincipal actor);

  List<OutboundWebhookSubscriptionDto.EventTypeResponse> listEventTypes();
}
