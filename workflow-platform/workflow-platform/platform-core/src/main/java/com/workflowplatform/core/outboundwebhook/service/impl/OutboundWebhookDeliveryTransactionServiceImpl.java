package com.workflowplatform.core.outboundwebhook.service.impl;

import com.workflowplatform.core.outboundwebhook.client.OutboundWebhookHttpClient.DeliveryResult;
import com.workflowplatform.core.outboundwebhook.entity.OutboundWebhookDeliveryAttemptEntity;
import com.workflowplatform.core.outboundwebhook.entity.OutboundWebhookEndpointEntity;
import com.workflowplatform.core.outboundwebhook.entity.OutboundWebhookEventEntity;
import com.workflowplatform.core.outboundwebhook.entity.enums.OutboundWebhookEventStatus;
import com.workflowplatform.core.outboundwebhook.repository.OutboundWebhookDeliveryAttemptRepository;
import com.workflowplatform.core.outboundwebhook.repository.OutboundWebhookEndpointRepository;
import com.workflowplatform.core.outboundwebhook.repository.OutboundWebhookEventRepository;
import com.workflowplatform.core.outboundwebhook.service.OutboundWebhookDeliveryTransactionService;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OutboundWebhookDeliveryTransactionServiceImpl
    implements OutboundWebhookDeliveryTransactionService {

  private final OutboundWebhookEventRepository eventRepository;
  private final OutboundWebhookEndpointRepository endpointRepository;
  private final OutboundWebhookDeliveryAttemptRepository attemptRepository;

  @Override
  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public List<UUID> claimDueEvents(
      int batchSize, String workerId, Instant now, Instant leaseUntil) {
    List<OutboundWebhookEventEntity> events =
        eventRepository.findDueForUpdate(now, PageRequest.of(0, Math.max(1, batchSize)));

    for (OutboundWebhookEventEntity event : events) {
      event.claim(workerId, leaseUntil, now);
    }

    eventRepository.saveAll(events);

    return events.stream().map(OutboundWebhookEventEntity::getId).toList();
  }

  @Override
  @Transactional(readOnly = true)
  public OutboundWebhookEventEntity loadClaimedEvent(UUID eventId, String workerId, Instant now) {
    OutboundWebhookEventEntity event =
        eventRepository
            .findById(eventId)
            .orElseThrow(() -> new IllegalArgumentException("OUTBOUND_WEBHOOK_EVENT_NOT_FOUND"));

    requireOwnedLease(event, workerId, now);

    return event;
  }

  @Override
  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public void completeDelivery(UUID eventId, String workerId, DeliveryResult result, Instant now) {
    OutboundWebhookEventEntity event =
        eventRepository
            .findById(eventId)
            .orElseThrow(() -> new IllegalArgumentException("OUTBOUND_WEBHOOK_EVENT_NOT_FOUND"));

    requireOwnedLease(event, workerId, now);

    OutboundWebhookDeliveryAttemptEntity attempt =
        OutboundWebhookDeliveryAttemptEntity.create(event, result, now);

    attemptRepository.save(attempt);

    OutboundWebhookEndpointEntity endpoint =
        endpointRepository.findById(event.getEndpointId()).orElse(null);

    if (result.success()) {
      event.completeSuccess(result, now);

      if (endpoint != null) {
        endpoint.recordSuccess(now);
        endpointRepository.save(endpoint);
      }
    } else {
      int currentAttemptNumber = event.getAttemptCount() + 1;

      var retryDecision =
          event
              .getDeliveryPolicySnapshot()
              .decideRetry(currentAttemptNumber, result, event.getDeadline(), now);

      event.completeFailure(result, retryDecision, now);

      if (endpoint != null) {
        endpoint.recordFailure(resolveFailureReason(result), now);

        endpointRepository.save(endpoint);
      }
    }

    eventRepository.save(event);
  }

  @Override
  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public int releaseExpiredLeases(int batchSize, Instant now) {
    List<OutboundWebhookEventEntity> events =
        eventRepository.findExpiredLeasesForUpdate(now, PageRequest.of(0, Math.max(1, batchSize)));

    for (OutboundWebhookEventEntity event : events) {
      event.releaseExpiredLease(now);
    }

    eventRepository.saveAll(events);

    return events.size();
  }

  @Override
  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public CleanupResult cleanup(
      Instant deliveredBefore, Instant deadLetterBefore, Instant attemptsBefore) {
    int deletedAttempts = attemptRepository.deleteByOccurredAtBefore(attemptsBefore);

    int deletedDeliveredEvents =
        eventRepository.deleteWithoutAttemptsByStatusAndUpdatedAtBefore(
            OutboundWebhookEventStatus.DELIVERED, deliveredBefore);

    int deletedDeadLetterEvents =
        eventRepository.deleteWithoutAttemptsByStatusAndUpdatedAtBefore(
            OutboundWebhookEventStatus.DEAD_LETTER, deadLetterBefore);

    return new CleanupResult(deletedAttempts, deletedDeliveredEvents, deletedDeadLetterEvents);
  }

  private void requireOwnedLease(OutboundWebhookEventEntity event, String workerId, Instant now) {
    if (event.getStatus() != OutboundWebhookEventStatus.PROCESSING) {
      throw new IllegalStateException("OUTBOUND_WEBHOOK_EVENT_NOT_PROCESSING");
    }

    if (event.getLeaseOwner() == null || !event.getLeaseOwner().equals(workerId)) {
      throw new IllegalStateException("OUTBOUND_WEBHOOK_EVENT_LEASE_NOT_OWNED");
    }

    if (event.getLeaseUntil() == null || !event.getLeaseUntil().isAfter(now)) {
      throw new IllegalStateException("OUTBOUND_WEBHOOK_EVENT_LEASE_EXPIRED");
    }
  }

  private String resolveFailureReason(DeliveryResult result) {
    if (result.errorMessage() != null && !result.errorMessage().isBlank()) {
      return result.errorMessage();
    }

    if (result.httpStatus() != null) {
      return "HTTP_" + result.httpStatus();
    }

    if (result.failureClass() != null) {
      return result.failureClass().name();
    }

    return "OUTBOUND_WEBHOOK_DELIVERY_FAILED";
  }
}
