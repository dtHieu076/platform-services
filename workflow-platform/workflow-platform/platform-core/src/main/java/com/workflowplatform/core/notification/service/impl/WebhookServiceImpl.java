package com.workflowplatform.core.notification.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.workflowplatform.core.notification.dto.request.CreateWebhookSubscriptionRequest;
import com.workflowplatform.core.notification.dto.request.ListRequest;
import com.workflowplatform.core.notification.dto.response.WebhookDeliveryLogPageResponse;
import com.workflowplatform.core.notification.dto.response.WebhookSubscriptionPageResponse;
import com.workflowplatform.core.notification.dto.response.WebhookSubscriptionResponse;
import com.workflowplatform.core.notification.entity.WebhookDeliveryLogEntity;
import com.workflowplatform.core.notification.entity.WebhookSubscriptionEntity;
import com.workflowplatform.core.notification.integration.NotificationEncryptionPort;
import com.workflowplatform.core.notification.integration.NotificationHttpDeliveryPort;
import com.workflowplatform.core.notification.integration.NotificationSigningPort;
import com.workflowplatform.core.notification.integration.NotificationTimePort;
import com.workflowplatform.core.notification.integration.NotificationTokenGeneratorPort;
import com.workflowplatform.core.notification.mapper.NotificationMapper;
import com.workflowplatform.core.notification.policy.NotificationScopePolicy;
import com.workflowplatform.core.notification.repository.WebhookDeliveryLogRepository;
import com.workflowplatform.core.notification.repository.WebhookSubscriptionRepository;
import com.workflowplatform.core.notification.service.WebhookService;
import com.workflowplatform.core.shared.security.ActorPrincipal;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class WebhookServiceImpl implements WebhookService {

  private static final int SECRET_LENGTH_BYTES = 32;

  private final WebhookSubscriptionRepository subscriptions;
  private final WebhookDeliveryLogRepository logs;

  private final NotificationTokenGeneratorPort tokenGenerator;
  private final NotificationEncryptionPort encryption;
  private final NotificationSigningPort signing;
  private final NotificationHttpDeliveryPort delivery;
  private final NotificationTimePort time;

  private final NotificationScopePolicy scopePolicy;
  private final ObjectMapper objectMapper;

  // ============================================================
  // 1. CREATE SUBSCRIPTION
  // ============================================================

  @Override
  public WebhookSubscriptionResponse createSubscription(
      UUID environmentId, CreateWebhookSubscriptionRequest request, ActorPrincipal actor) {

    Objects.requireNonNull(request, "request");
    scopePolicy.requireEnvironment(environmentId);

    String rawSecret = tokenGenerator.generateSecret(SECRET_LENGTH_BYTES);
    String encryptedSecret = encryption.encrypt(rawSecret);

    WebhookSubscriptionEntity entity =
        WebhookSubscriptionEntity.create(
            environmentId,
            request.targetUrl(),
            request.eventTypes(),
            request.description(),
            request.scopeProcessDefinitionId(),
            encryptedSecret,
            actor.id(),
            time.now());

    return NotificationMapper.toWebhookSubscription(subscriptions.save(entity));
  }

  // ============================================================
  // 2. DELETE SUBSCRIPTION
  // ============================================================

  @Override
  public void deleteSubscription(UUID environmentId, UUID subscriptionId) {
    scopePolicy.requireEnvironment(environmentId);
    subscriptions.deleteById(subscriptionId);
  }

  // ============================================================
  // 3. LIST SUBSCRIPTIONS
  // ============================================================

  @Override
  @Transactional(readOnly = true)
  public WebhookSubscriptionPageResponse listSubscriptions(
      UUID environmentId, ListRequest request) {

    Objects.requireNonNull(request, "request");

    var page =
        subscriptions.findByEnvironmentId(
            environmentId, PageRequest.of(request.safePage() - 1, request.safePageSize()));

    var items = page.getContent().stream().map(NotificationMapper::toWebhookSubscription).toList();

    return new WebhookSubscriptionPageResponse(
        items, page.getTotalElements(), request.safePage(), request.safePageSize());
  }

  // ============================================================
  // 4. LIST DELIVERY LOGS
  // ============================================================

  @Override
  @Transactional(readOnly = true)
  public WebhookDeliveryLogPageResponse listDeliveryLogs(
      UUID environmentId, UUID subscriptionId, ListRequest request) {

    Objects.requireNonNull(request, "request");

    var page =
        logs.findByWebhookSubscriptionId(
            subscriptionId, PageRequest.of(request.safePage() - 1, request.safePageSize()));

    var items = page.getContent().stream().map(NotificationMapper::toDeliveryLog).toList();

    return new WebhookDeliveryLogPageResponse(
        items, page.getTotalElements(), request.safePage(), request.safePageSize());
  }

  // ============================================================
  // 5. DISPATCH EVENT
  // ============================================================

  @Override
  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public void dispatchEvent(UUID environmentId, String eventType, Map<String, Object> payload) {
    Objects.requireNonNull(environmentId, "environmentId");
    Objects.requireNonNull(eventType, "eventType");

    String payloadJson = serializePayload(payload);

    for (WebhookSubscriptionEntity sub :
        subscriptions.findByEnvironmentIdAndActiveTrue(environmentId)) {

      if (!matchesEventType(sub, eventType)) {
        continue;
      }

      boolean success = false;
      String errorMessage = null;

      try {
        String rawSecret = encryption.decrypt(sub.getSecretEncrypted());
        String signature = signing.sign(payloadJson, rawSecret);
        success = delivery.deliver(sub.getTargetUrl(), payloadJson, signature);
      } catch (RuntimeException ex) {
        errorMessage = ex.getMessage();
      }

      logs.save(
          WebhookDeliveryLogEntity.create(
              environmentId, sub.getId(), eventType, payloadJson, success, errorMessage));
    }
  }

  // ============================================================
  // PRIVATE
  // ============================================================

  private boolean matchesEventType(WebhookSubscriptionEntity sub, String eventType) {
    return sub.eventTypes().stream().anyMatch(e -> e.equals(eventType));
  }

  private String serializePayload(Map<String, Object> payload) {
    if (payload == null || payload.isEmpty()) {
      return "{}";
    }
    try {
      return objectMapper.writeValueAsString(payload);
    } catch (JsonProcessingException ex) {
      throw new IllegalStateException("WEBHOOK_PAYLOAD_SERIALIZATION_FAILED", ex);
    }
  }
}
