package com.workflowplatform.core.notification.policy;

import org.springframework.stereotype.Component;

@Component
public class WebhookDeliveryPolicy {

  private static final int MAX_ATTEMPTS = 3;

  public boolean canAttempt(int attemptNumber) {
    return attemptNumber > 0 && attemptNumber <= MAX_ATTEMPTS;
  }
}
