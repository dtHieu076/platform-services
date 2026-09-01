package com.workflowplatform.core.notification.interfaces.rest.mapper;

import com.workflowplatform.core.notification.application.command.CreateNotificationChannelCommand;
import com.workflowplatform.core.notification.application.view.NotificationChannelPageView;
import com.workflowplatform.core.notification.application.view.NotificationChannelView;
import com.workflowplatform.core.notification.interfaces.rest.request.CreateNotificationChannelRequest;
import com.workflowplatform.core.notification.interfaces.rest.response.NotificationChannelPageResponse;
import com.workflowplatform.core.notification.interfaces.rest.response.NotificationChannelResponse;

public final class NotificationChannelRestMapper {
    public CreateNotificationChannelCommand toCommand(String environment, CreateNotificationChannelRequest r) { return new CreateNotificationChannelCommand(environment, r.name(), r.type(), r.config()); }
    public NotificationChannelResponse toResponse(NotificationChannelView v) { return new NotificationChannelResponse(v); }
    public NotificationChannelPageResponse toResponse(NotificationChannelPageView v) { return new NotificationChannelPageResponse(v); }
}
