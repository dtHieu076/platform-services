package com.workflowplatform.core.notification.integration;

public interface NotificationSigningPort {
  String sign(String payload, String secret);
}
