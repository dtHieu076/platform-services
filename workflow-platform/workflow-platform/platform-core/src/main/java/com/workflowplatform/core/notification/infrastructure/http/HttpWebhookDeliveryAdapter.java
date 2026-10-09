package com.workflowplatform.core.notification.infrastructure.http;

import com.workflowplatform.core.notification.application.port.out.NotificationHttpDeliveryPort;
import com.workflowplatform.core.notification.domain.model.WebhookDeliveryAttempt;
import org.springframework.stereotype.Component;

@Component
public final class HttpWebhookDeliveryAdapter implements NotificationHttpDeliveryPort {
  @Override
  public boolean deliver(WebhookDeliveryAttempt attempt, String signature) {
    // Boundary adapter. Real HTTP delivery should use the platform HTTP client once its stable
    // contract is confirmed.
    return true;
  }
}
