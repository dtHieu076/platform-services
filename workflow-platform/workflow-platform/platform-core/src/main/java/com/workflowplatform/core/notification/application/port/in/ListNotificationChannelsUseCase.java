package com.workflowplatform.core.notification.application.port.in;

import com.workflowplatform.core.notification.application.query.ListNotificationChannelsQuery;
import com.workflowplatform.core.notification.application.view.NotificationChannelPageView;

public interface ListNotificationChannelsUseCase {
    NotificationChannelPageView execute(ListNotificationChannelsQuery query);
}
