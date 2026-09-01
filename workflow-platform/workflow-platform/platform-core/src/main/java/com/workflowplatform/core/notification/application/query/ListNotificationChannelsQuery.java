package com.workflowplatform.core.notification.application.query;

public record ListNotificationChannelsQuery(String environment, int page, int pageSize) {
}
