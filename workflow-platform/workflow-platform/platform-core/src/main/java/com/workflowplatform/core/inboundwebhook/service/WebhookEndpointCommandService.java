package com.workflowplatform.core.inboundwebhook.service;

import com.workflowplatform.core.inboundwebhook.dto.request.CreateWebhookEndpointRequest;
import com.workflowplatform.core.inboundwebhook.dto.request.RotateWebhookSecretRequest;
import com.workflowplatform.core.inboundwebhook.dto.request.UpdateWebhookEndpointRequest;
import com.workflowplatform.core.inboundwebhook.dto.response.WebhookEndpointCreatedResponse;
import com.workflowplatform.core.inboundwebhook.dto.response.WebhookEndpointResponse;
import com.workflowplatform.core.inboundwebhook.dto.response.WebhookTestResultResponse;
import java.util.UUID;

public interface WebhookEndpointCommandService {

  WebhookEndpointCreatedResponse create(
      UUID environmentId, CreateWebhookEndpointRequest request, UUID actorId);

  WebhookEndpointResponse update(
      UUID environmentId, UUID endpointId, UpdateWebhookEndpointRequest request, UUID actorId);

  WebhookEndpointCreatedResponse rotateSecret(
      UUID environmentId, UUID endpointId, RotateWebhookSecretRequest request, UUID actorId);

  void enable(UUID environmentId, UUID endpointId, UUID actorId);

  void disable(UUID environmentId, UUID endpointId, UUID actorId);

  void delete(UUID environmentId, UUID endpointId, UUID actorId);

  WebhookTestResultResponse test(UUID environmentId, UUID endpointId, UUID actorId);
}
