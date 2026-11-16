package com.workflowplatform.core.outboundwebhook.service;

import com.workflowplatform.core.outboundwebhook.client.OutboundWebhookHttpClient.DeliveryResult;
import com.workflowplatform.core.outboundwebhook.entity.OutboundWebhookEventEntity;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface OutboundWebhookDeliveryTransactionService {

  List<UUID> claimDueEvents(int batchSize, String workerId, Instant now, Instant leaseUntil);

  OutboundWebhookEventEntity loadClaimedEvent(UUID eventId, String workerId, Instant now);

  void completeDelivery(UUID eventId, String workerId, DeliveryResult result, Instant now);

  int releaseExpiredLeases(int batchSize, Instant now);

  CleanupResult cleanup(Instant deliveredBefore, Instant deadLetterBefore, Instant attemptsBefore);

  record CleanupResult(int deliveryAttempts, int deliveredEvents, int deadLetterEvents) {}
}
