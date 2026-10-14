package com.workflowplatform.core.inboundwebhook.service;

import com.workflowplatform.core.inboundwebhook.entity.enums.WebhookEventStatus;
import java.util.Map;

public interface WebhookInboundService {

  InboundWebhookResult receive(InboundWebhookRequest request);

  /**
   * Input của public endpoint. Đã được controller extract từ HttpServletRequest để tránh dependency
   * servlet API trong service layer.
   */
  record InboundWebhookRequest(
      String endpointId,
      String pathSecret,
      String httpMethod,
      String sourceIp,
      String userAgent,
      Map<String, String> headers, // lowercase keys
      String rawBody) {}

  /** Output của pipeline. */
  record InboundWebhookResult(int httpStatus, WebhookEventStatus eventStatus, String message) {

    public static InboundWebhookResult ok(WebhookEventStatus status) {
      return new InboundWebhookResult(200, status, null);
    }

    public static InboundWebhookResult error(
        int status, WebhookEventStatus eventStatus, String message) {
      return new InboundWebhookResult(status, eventStatus, message);
    }
  }
}
