package com.workflowplatform.core.processdefinition.integration;

import java.util.UUID;

/**
 * Port để module processdefinition validate webhook endpoint khi deploy BPMN có message catch
 * event. Adapter thật dùng WebhookEndpointRepository của module inboundwebhook.
 */
public interface MessageEventWebhookPort {

  /**
   * Validate webhook tồn tại, đúng environment, đang enabled, actionType khớp với element type: -
   * elementType = "startEvent" → yêu cầu actionType = "start_process" - elementType =
   * "intermediateCatchEvent" → yêu cầu actionType = "correlate_message" - elementType =
   * "receiveTask" → yêu cầu actionType = "correlate_message"
   *
   * @throws com.workflowplatform.core.shared.error.BusinessException nếu fail
   */
  void validateForMessageEvent(
      UUID environmentId, UUID webhookEndpointId, String messageName, String elementType);
}
