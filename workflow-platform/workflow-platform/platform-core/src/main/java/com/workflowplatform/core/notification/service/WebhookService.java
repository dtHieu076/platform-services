package com.workflowplatform.core.notification.service;

import com.workflowplatform.core.notification.dto.request.CreateWebhookSubscriptionRequest;
import com.workflowplatform.core.notification.dto.request.ListRequest;
import com.workflowplatform.core.notification.dto.response.WebhookDeliveryLogPageResponse;
import com.workflowplatform.core.notification.dto.response.WebhookSubscriptionPageResponse;
import com.workflowplatform.core.notification.dto.response.WebhookSubscriptionResponse;
import com.workflowplatform.core.shared.security.ActorPrincipal;
import java.util.Map;
import java.util.UUID;

public interface WebhookService {

  // ============================================================
  // SUBSCRIPTION
  // ============================================================

  WebhookSubscriptionResponse createSubscription(
      UUID environmentId, CreateWebhookSubscriptionRequest request, ActorPrincipal actor);

  void deleteSubscription(UUID environmentId, UUID subscriptionId);

  WebhookSubscriptionPageResponse listSubscriptions(UUID environmentId, ListRequest request);

  // ============================================================
  // DELIVERY LOG
  // ============================================================

  WebhookDeliveryLogPageResponse listDeliveryLogs(
      UUID environmentId, UUID subscriptionId, ListRequest request);

  // ============================================================
  // DISPATCH (internal — called by event handlers)
  // ============================================================

  void dispatchEvent(UUID environmentId, String eventType, Map<String, Object> payload);
}
