package com.workflowplatform.core.inboundwebhook.service;

import com.workflowplatform.core.inboundwebhook.dto.request.ListWebhookEndpointsRequest;
import com.workflowplatform.core.inboundwebhook.dto.request.ListWebhookEventsRequest;
import com.workflowplatform.core.inboundwebhook.dto.response.WebhookEndpointPageResponse;
import com.workflowplatform.core.inboundwebhook.dto.response.WebhookEndpointResponse;
import com.workflowplatform.core.inboundwebhook.dto.response.WebhookEventDetailResponse;
import com.workflowplatform.core.inboundwebhook.dto.response.WebhookEventPageResponse;
import com.workflowplatform.core.inboundwebhook.dto.response.WebhookStatsResponse;
import java.util.UUID;

public interface WebhookEndpointQueryService {

  WebhookEndpointPageResponse list(UUID environmentId, ListWebhookEndpointsRequest request);

  WebhookEndpointResponse detail(UUID environmentId, UUID endpointId);

  WebhookEventPageResponse listEvents(
      UUID environmentId, UUID endpointId, ListWebhookEventsRequest request);

  WebhookEventDetailResponse eventDetail(UUID environmentId, UUID endpointId, UUID eventId);

  WebhookStatsResponse stats(UUID environmentId, UUID endpointId);
}
