package com.workflowplatform.core.notification.infrastructure.webhook;

import com.workflowplatform.core.notification.application.command.DispatchWebhookEventCommand;
import com.workflowplatform.core.notification.application.port.in.DispatchWebhookEventUseCase;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public final class WebhookDispatcher {
  private final DispatchWebhookEventUseCase dispatchWebhookEvent;

  public void dispatch(UUID environmentId, String eventType, Map<String, Object> payload) {
    dispatchWebhookEvent.execute(
        new DispatchWebhookEventCommand(environmentId, eventType, payload));
  }
}
