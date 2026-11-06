package com.workflowplatform.core.selfhealing.integration.notification;

import java.util.Map;
import java.util.UUID;

public interface NotificationPort {

  void dispatch(UUID environmentId, String eventType, Map<String, Object> payload);
}
