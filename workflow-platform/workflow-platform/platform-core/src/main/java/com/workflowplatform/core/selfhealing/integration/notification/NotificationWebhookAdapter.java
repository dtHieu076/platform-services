package com.workflowplatform.core.selfhealing.integration.notification;

import com.workflowplatform.core.notification.service.WebhookService;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationWebhookAdapter implements NotificationPort {

  private final WebhookService webhookService;

  @Override
  public void dispatch(UUID environmentId, String eventType, Map<String, Object> payload) {
    try {
      webhookService.dispatchEvent(environmentId, eventType, payload);
    } catch (RuntimeException ex) {
      log.warn(
          "selfhealing_notification_failed env={} type={} error={}",
          environmentId,
          eventType,
          ex.getMessage());
    }
  }
}
