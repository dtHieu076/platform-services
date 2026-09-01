package com.workflowplatform.core.notification.interfaces.rest.request;

import java.util.Map;

public record CreateNotificationChannelRequest(String name, String type, Map<String, Object> config) {
}
