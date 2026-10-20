package com.workflowplatform.core.processdefinition.integration.adapter;

import com.workflowplatform.core.inboundwebhook.entity.WebhookEndpointEntity;
import com.workflowplatform.core.inboundwebhook.repository.WebhookEndpointRepository;
import com.workflowplatform.core.processdefinition.integration.MessageEventWebhookPort;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MessageEventWebhookAdapter implements MessageEventWebhookPort {

  private static final String ACTION_CORRELATE_MESSAGE = "correlate_message";
  private static final String ACTION_START_PROCESS = "start_process";

  private final WebhookEndpointRepository repository;

  @Override
  public void validateForMessageEvent(
      UUID environmentId, UUID webhookEndpointId, String messageName, String elementType) {

    if (environmentId == null || webhookEndpointId == null) {
      throw BusinessException.of(
          ErrorCode.VALIDATION_ERROR, "Webhook assignment is missing required identifiers");
    }

    WebhookEndpointEntity endpoint =
        repository
            .findByIdAndEnvironmentIdAndDeletedAtIsNull(webhookEndpointId, environmentId)
            .orElseThrow(
                () ->
                    BusinessException.of(
                        ErrorCode.WEBHOOK_ENDPOINT_NOT_FOUND,
                        "Webhook endpoint not found in current environment: " + webhookEndpointId));

    if (!endpoint.isEnabled()) {
      throw BusinessException.of(
          ErrorCode.VALIDATION_ERROR, "Webhook endpoint is disabled: " + endpoint.getName());
    }

    String expectedAction =
        "startEvent".equalsIgnoreCase(elementType)
            ? ACTION_START_PROCESS
            : ACTION_CORRELATE_MESSAGE;

    if (!expectedAction.equals(endpoint.getActionType())) {
      throw BusinessException.of(
          ErrorCode.VALIDATION_ERROR,
          "Webhook endpoint '"
              + endpoint.getName()
              + "' has actionType="
              + endpoint.getActionType()
              + " but BPMN message event requires "
              + expectedAction);
    }
  }
}
