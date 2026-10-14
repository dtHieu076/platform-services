package com.workflowplatform.core.inboundwebhook.dto.request;

import java.util.Map;

public record TestWebhookEndpointRequest(Map<String, Object> payload, Boolean skipTrigger) {

  public TestWebhookEndpointRequest {
    payload = payload == null ? Map.of() : Map.copyOf(payload);
  }

  /** true = chỉ verify signature + mapping, không thực sự trigger workflow. */
  public boolean skipTriggerOrDefault() {
    return Boolean.TRUE.equals(skipTrigger);
  }
}
