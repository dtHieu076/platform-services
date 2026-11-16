package com.workflowplatform.core.outboundwebhook.service;

import com.workflowplatform.core.outboundwebhook.dto.OutboundWebhookDeliveryDto.ReplayRequest;
import com.workflowplatform.core.outboundwebhook.dto.OutboundWebhookDeliveryDto.ReplayResult;
import com.workflowplatform.core.shared.security.ActorPrincipal;
import java.time.Instant;
import java.util.UUID;

public interface OutboundWebhookDeliveryService {

  void publish(OutboundWebhookPublisher.OutboundWebhookMessage message);

  int dispatchDue(int batchSize);

  int releaseExpiredLeases(int batchSize);

  ReplayResult replay(
      UUID environmentId, UUID eventId, ReplayRequest request, ActorPrincipal actor);

  int checkHealth();

  OutboundWebhookDeliveryTransactionService.CleanupResult cleanup(
      Instant deliveredBefore, Instant deadLetterBefore, Instant attemptsBefore);
}
