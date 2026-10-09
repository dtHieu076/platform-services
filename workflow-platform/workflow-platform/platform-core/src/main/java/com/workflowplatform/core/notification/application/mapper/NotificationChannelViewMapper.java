package com.workflowplatform.core.notification.application.mapper;

import com.workflowplatform.core.notification.application.view.NotificationChannelView;
import com.workflowplatform.core.notification.domain.model.NotificationChannel;
import org.springframework.stereotype.Component;

@Component
public final class NotificationChannelViewMapper {
  public NotificationChannelView toView(NotificationChannel channel) {
    return new NotificationChannelView(
        channel.id().value(), channel.name(), channel.type().value(), channel.createdAt());
  }
}
