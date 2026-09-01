package com.workflowplatform.core.notification.application.port.out;

import com.workflowplatform.core.notification.application.query.ListNotificationChannelsQuery;
import com.workflowplatform.core.notification.application.view.NotificationChannelPageView;
import com.workflowplatform.core.notification.domain.model.NotificationChannel;
import java.util.Optional;
import java.util.UUID;

public interface NotificationChannelRepositoryPort {
    NotificationChannel save(NotificationChannel channel);
    Optional<NotificationChannel> findById(UUID id);
    void delete(UUID id);
    NotificationChannelPageView list(ListNotificationChannelsQuery query);
}
