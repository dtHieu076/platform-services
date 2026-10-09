package com.workflowplatform.core.notification.domain.policy;

import com.workflowplatform.core.notification.domain.model.WebhookDeliveryAttempt;
import org.springframework.stereotype.Component;

@Component
public final class WebhookDeliveryPolicy {
  private static final int MAX_ATTEMPTS = 3;

  public boolean canAttempt(WebhookDeliveryAttempt attempt) {
    return attempt != null
        && attempt.attemptNumber() > 0
        && attempt.attemptNumber() <= MAX_ATTEMPTS;
  }
}
