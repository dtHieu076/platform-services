package com.workflowplatform.core.notification.application.usecase;

import com.workflowplatform.core.notification.application.port.in.ListNotificationChannelsUseCase;
import com.workflowplatform.core.notification.application.port.out.NotificationChannelRepositoryPort;
import com.workflowplatform.core.notification.application.query.ListNotificationChannelsQuery;
import com.workflowplatform.core.notification.application.view.NotificationChannelPageView;

public final class ListNotificationChannelsHandler implements ListNotificationChannelsUseCase {
    private final NotificationChannelRepositoryPort repository;
    public ListNotificationChannelsHandler(NotificationChannelRepositoryPort repository) { this.repository = repository; }
    public NotificationChannelPageView execute(ListNotificationChannelsQuery query) { return repository.list(query); }
}
