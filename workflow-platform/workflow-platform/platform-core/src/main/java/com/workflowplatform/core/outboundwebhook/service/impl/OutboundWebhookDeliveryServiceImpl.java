package com.workflowplatform.core.outboundwebhook.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.workflowplatform.core.outboundwebhook.client.OutboundWebhookHttpClient;
import com.workflowplatform.core.outboundwebhook.client.OutboundWebhookHttpClient.DeliveryRequest;
import com.workflowplatform.core.outboundwebhook.client.OutboundWebhookHttpClient.DeliveryResult;
import com.workflowplatform.core.outboundwebhook.dto.OutboundWebhookDeliveryDto.ReplayRequest;
import com.workflowplatform.core.outboundwebhook.dto.OutboundWebhookDeliveryDto.ReplayResult;
import com.workflowplatform.core.outboundwebhook.entity.OutboundWebhookAggregationEntity;
import com.workflowplatform.core.outboundwebhook.entity.OutboundWebhookEndpointEntity;
import com.workflowplatform.core.outboundwebhook.entity.OutboundWebhookEventEntity;
import com.workflowplatform.core.outboundwebhook.entity.OutboundWebhookSubscriptionEntity;
import com.workflowplatform.core.outboundwebhook.entity.OutboundWebhookSubscriptionEntity.Trigger;
import com.workflowplatform.core.outboundwebhook.entity.enums.OutboundWebhookStatus;
import com.workflowplatform.core.outboundwebhook.repository.OutboundWebhookAggregationRepository;
import com.workflowplatform.core.outboundwebhook.repository.OutboundWebhookEndpointRepository;
import com.workflowplatform.core.outboundwebhook.repository.OutboundWebhookEventRepository;
import com.workflowplatform.core.outboundwebhook.repository.OutboundWebhookSubscriptionRepository;
import com.workflowplatform.core.outboundwebhook.service.OutboundWebhookDeliveryService;
import com.workflowplatform.core.outboundwebhook.service.OutboundWebhookDeliveryTransactionService;
import com.workflowplatform.core.outboundwebhook.service.OutboundWebhookPublisher;
import com.workflowplatform.core.outboundwebhook.service.OutboundWebhookRateLimiter;
import com.workflowplatform.core.platform.security.crypto.AesGcmCipher;
import com.workflowplatform.core.platform.security.crypto.HmacSigner;
import com.workflowplatform.core.shared.port.ClockPort;
import com.workflowplatform.core.shared.security.ActorPrincipal;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OutboundWebhookDeliveryServiceImpl
    implements OutboundWebhookDeliveryService, OutboundWebhookPublisher {

  private static final Duration DELIVERY_LEASE_DURATION = Duration.ofSeconds(90);

  private static final int AUTO_PAUSE_FAILURE_THRESHOLD = 100;

  private static final Duration AUTO_PAUSE_NO_SUCCESS_DURATION = Duration.ofHours(24);

  private static final String WEBHOOK_VERSION = "1.0";

  private final OutboundWebhookSubscriptionRepository subscriptions;
  private final OutboundWebhookEndpointRepository endpoints;
  private final OutboundWebhookEventRepository events;
  private final OutboundWebhookAggregationRepository aggregations;
  private final OutboundWebhookDeliveryTransactionService deliveryTransactionService;
  private final OutboundWebhookHttpClient client;
  private final OutboundWebhookRateLimiter rateLimiter;
  private final AesGcmCipher cipher;
  private final HmacSigner signer;
  private final ClockPort clock;
  private final ObjectMapper mapper;

  @Override
  @Transactional
  public void publish(OutboundWebhookMessage message) {
    Instant now = clock.now();

    Map<String, Object> matchingPayload = buildMatchingPayload(message);

    List<OutboundWebhookSubscriptionEntity> candidates =
        subscriptions.findCandidates(message.environmentId(), message.eventType());

    for (OutboundWebhookSubscriptionEntity subscription : candidates) {
      if (!subscription.matches(message.eventType(), matchingPayload, now)) {
        continue;
      }

      OutboundWebhookEndpointEntity endpoint =
          endpoints.findById(subscription.getEndpointId()).orElse(null);

      if (endpoint == null || !endpoint.isDeliverable()) {
        continue;
      }

      if (subscription.getTrigger().isImmediate()) {
        publishImmediate(message, subscription, endpoint, now);
      } else {
        publishAggregate(message, matchingPayload, subscription, endpoint, now);
      }
    }
  }

  @Override
  public int dispatchDue(int batchSize) {
    Instant now = clock.now();
    String workerId = UUID.randomUUID().toString();

    List<UUID> claimedEventIds =
        deliveryTransactionService.claimDueEvents(
            Math.max(1, batchSize), workerId, now, now.plus(DELIVERY_LEASE_DURATION));

    for (UUID eventId : claimedEventIds) {
      deliverOutsideTransaction(eventId, workerId);
    }

    return claimedEventIds.size();
  }

  @Override
  public int releaseExpiredLeases(int batchSize) {
    return deliveryTransactionService.releaseExpiredLeases(Math.max(1, batchSize), clock.now());
  }

  @Override
  @Transactional
  public ReplayResult replay(
      UUID environmentId, UUID eventId, ReplayRequest request, ActorPrincipal actor) {
    OutboundWebhookEventEntity event =
        events
            .findByIdAndEnvironmentId(eventId, environmentId)
            .orElseThrow(() -> new IllegalArgumentException("OUTBOUND_WEBHOOK_EVENT_NOT_FOUND"));

    OutboundWebhookEndpointEntity endpoint =
        endpoints
            .findById(event.getEndpointId())
            .orElseThrow(() -> new IllegalArgumentException("OUTBOUND_WEBHOOK_ENDPOINT_NOT_FOUND"));

    requireCanManage(actor, endpoint.getOwnerTeamId());

    event.replay(clock.now());
    events.save(event);

    return new ReplayResult(1);
  }

  @Override
  @Transactional
  public int checkHealth() {
    Instant now = clock.now();
    int autoPausedCount = 0;

    List<OutboundWebhookEndpointEntity> activeEndpoints =
        endpoints.findByStatusAndDeletedAtIsNull(OutboundWebhookStatus.ACTIVE);

    for (OutboundWebhookEndpointEntity endpoint : activeEndpoints) {
      boolean shouldAutoPause =
          endpoint.shouldAutoPause(
              AUTO_PAUSE_FAILURE_THRESHOLD, AUTO_PAUSE_NO_SUCCESS_DURATION, now);

      if (!shouldAutoPause) {
        continue;
      }

      endpoint.autoPause("OUTBOUND_WEBHOOK_HEALTH_POLICY", now);

      endpoints.save(endpoint);
      autoPausedCount++;
    }

    return autoPausedCount;
  }

  @Override
  public OutboundWebhookDeliveryTransactionService.CleanupResult cleanup(
      Instant deliveredBefore, Instant deadLetterBefore, Instant attemptsBefore) {
    OutboundWebhookDeliveryTransactionService.CleanupResult result =
        deliveryTransactionService.cleanup(deliveredBefore, deadLetterBefore, attemptsBefore);

    aggregations.deleteByWindowEndBefore(deadLetterBefore);

    return result;
  }

  private void publishImmediate(
      OutboundWebhookMessage message,
      OutboundWebhookSubscriptionEntity subscription,
      OutboundWebhookEndpointEntity endpoint,
      Instant now) {
    boolean alreadyExists =
        events.existsBySubscriptionIdAndSourceEventId(
            subscription.getId(), message.sourceEventId());

    if (alreadyExists) {
      return;
    }

    OutboundWebhookEventEntity event =
        OutboundWebhookEventEntity.createPending(
            message.sourceEventId(),
            message.environmentId(),
            subscription,
            endpoint,
            message.eventType(),
            message.schemaVersion(),
            message.aggregateId(),
            message.correlationKey(),
            message.data(),
            message.occurredAt(),
            now);

    events.save(event);
  }

  private void publishAggregate(
      OutboundWebhookMessage message,
      Map<String, Object> matchingPayload,
      OutboundWebhookSubscriptionEntity subscription,
      OutboundWebhookEndpointEntity endpoint,
      Instant now) {
    Trigger trigger = subscription.getTrigger();

    if (!trigger.requiresAggregation()) {
      throw new IllegalStateException("OUTBOUND_WEBHOOK_TRIGGER_MODE_UNSUPPORTED");
    }

    long windowSeconds = trigger.windowSeconds();

    Instant windowStart = calculateWindowStart(message.occurredAt(), windowSeconds);

    Instant windowEnd = windowStart.plusSeconds(windowSeconds);

    String groupKey = buildGroupKey(trigger.groupByFields(), matchingPayload);

    OutboundWebhookAggregationEntity aggregation =
        aggregations
            .findBySubscriptionIdAndGroupKeyAndWindowStart(
                subscription.getId(), groupKey, windowStart)
            .orElseGet(() ->
                OutboundWebhookAggregationEntity.create(
                    subscription.getId(), groupKey, windowStart, windowEnd, now));

    boolean thresholdReached =
        aggregation.record(trigger.threshold(), trigger.resolvedCooldownSeconds(), now);

    aggregations.save(aggregation);

    if (!thresholdReached) {
      return;
    }

    UUID aggregateSourceEventId =
        createAggregateSourceEventId(subscription.getId(), groupKey, windowStart);

    boolean alreadyExists =
        events.existsBySubscriptionIdAndSourceEventId(subscription.getId(), aggregateSourceEventId);

    if (alreadyExists) {
      return;
    }

    Map<String, Object> aggregatePayload = new LinkedHashMap<>(message.data());

    Map<String, Object> aggregationData = new LinkedHashMap<>();

    aggregationData.put("count", aggregation.getEventCount());
    aggregationData.put("windowStart", windowStart);
    aggregationData.put("windowEnd", windowEnd);
    aggregationData.put("groupKey", groupKey);
    aggregationData.put("threshold", trigger.threshold());

    aggregatePayload.put("aggregation", aggregationData);

    OutboundWebhookEventEntity event =
        OutboundWebhookEventEntity.createPending(
            aggregateSourceEventId,
            message.environmentId(),
            subscription,
            endpoint,
            message.eventType(),
            message.schemaVersion(),
            message.aggregateId(),
            groupKey,
            aggregatePayload,
            message.occurredAt(),
            now);

    events.save(event);
  }

  private void deliverOutsideTransaction(UUID eventId, String workerId) {
    Instant startedAt = clock.now();

    OutboundWebhookEventEntity event;

    try {
      event = deliveryTransactionService.loadClaimedEvent(eventId, workerId, startedAt);
    } catch (RuntimeException exception) {
      return;
    }

    OutboundWebhookEndpointEntity endpoint = endpoints.findById(event.getEndpointId()).orElse(null);

    if (endpoint == null) {
      completeWithFailure(
          event,
          workerId,
          DeliveryResult.internalFailure(0, "OUTBOUND_WEBHOOK_ENDPOINT_NOT_FOUND"));
      return;
    }

    OutboundWebhookRateLimiter.Decision decision =
        rateLimiter.acquire(endpoint.getId(), endpoint.getRateLimitPerSecond(), startedAt);

    if (!decision.allowed()) {
      completeWithFailure(
          event, workerId, DeliveryResult.transportFailure(0, "OUTBOUND_WEBHOOK_RATE_LIMITED"));
      return;
    }

    DeliveryResult result;

    try {
      String body = createDeliveryBody(event);
      long timestamp = startedAt.getEpochSecond();

      String decryptedSecret = cipher.decrypt(event.getSecretEncryptedSnapshot());

      String signature = signer.sign(timestamp + "." + body, decryptedSecret);

      DeliveryRequest request =
          new DeliveryRequest(
              event.getEndpointUrlSnapshot(),
              body,
              signature,
              timestamp,
              event.getTimeoutMsSnapshot(),
              event.getId().toString(),
              event.getEventType(),
              WEBHOOK_VERSION);

      result = client.deliver(request);
    } catch (RuntimeException exception) {
      result =
          DeliveryResult.internalFailure(
              0, exception.getClass().getSimpleName() + ": " + exception.getMessage());
    }

    deliveryTransactionService.completeDelivery(event.getId(), workerId, result, clock.now());
  }

  private void completeWithFailure(
      OutboundWebhookEventEntity event, String workerId, DeliveryResult result) {
    deliveryTransactionService.completeDelivery(event.getId(), workerId, result, clock.now());
  }

  private String createDeliveryBody(OutboundWebhookEventEntity event) {
    Map<String, Object> envelope = new LinkedHashMap<>();

    envelope.put("eventId", event.getSourceEventId());
    envelope.put("deliveryId", event.getId());
    envelope.put("eventType", event.getEventType());
    envelope.put("schemaVersion", event.getSchemaVersion());
    envelope.put("occurredAt", event.getOccurredAt());
    envelope.put("environmentId", event.getEnvironmentId());
    envelope.put("subscriptionId", event.getSubscriptionId());
    envelope.put("endpointId", event.getEndpointId());
    envelope.put("aggregateId", event.getAggregateId());
    envelope.put("correlationKey", event.getCorrelationKey());
    envelope.put("data", event.getPayloadJson());

    try {
      return mapper.writeValueAsString(envelope);
    } catch (JsonProcessingException exception) {
      throw new IllegalStateException("OUTBOUND_WEBHOOK_PAYLOAD_SERIALIZATION_FAILED", exception);
    }
  }

  private Map<String, Object> buildMatchingPayload(OutboundWebhookMessage message) {
    Map<String, Object> payload = new LinkedHashMap<>(message.data());

    payload.put("environmentId", message.environmentId());
    payload.put("processDefinitionId", message.processDefinitionId());
    payload.put("teamId", message.teamId());
    payload.put("aggregateId", message.aggregateId());
    payload.put("correlationKey", message.correlationKey());

    return payload;
  }

  private Instant calculateWindowStart(Instant occurredAt, long windowSeconds) {
    if (windowSeconds < 1) {
      throw new IllegalArgumentException("OUTBOUND_WEBHOOK_WINDOW_SECONDS_INVALID");
    }

    long epochSecond = occurredAt.getEpochSecond();

    return Instant.ofEpochSecond(epochSecond - Math.floorMod(epochSecond, windowSeconds));
  }

  private String buildGroupKey(List<String> fields, Map<String, Object> payload) {
    if (fields == null || fields.isEmpty()) {
      return "all";
    }

    return fields.stream()
        .map(field -> field + "=" + String.valueOf(readField(payload, field)))
        .collect(Collectors.joining("|"));
  }

  private Object readField(Map<String, Object> payload, String path) {
    Object current = payload;

    for (String segment : path.split("\\.")) {
      if (!(current instanceof Map<?, ?> map)) {
        return null;
      }

      current = map.get(segment);
    }

    return current;
  }

  private UUID createAggregateSourceEventId(
      UUID subscriptionId, String groupKey, Instant windowStart) {
    String value = subscriptionId + "|" + groupKey + "|" + windowStart;

    return UUID.nameUUIDFromBytes(value.getBytes(StandardCharsets.UTF_8));
  }

  private void requireCanManage(ActorPrincipal actor, UUID ownerTeamId) {
    if (actor.isPlatformAdmin()) {
      return;
    }

    if (!actor.teamScopeIds().contains(ownerTeamId)) {
      throw new SecurityException("OUTBOUND_WEBHOOK_ACCESS_DENIED");
    }
  }
}
