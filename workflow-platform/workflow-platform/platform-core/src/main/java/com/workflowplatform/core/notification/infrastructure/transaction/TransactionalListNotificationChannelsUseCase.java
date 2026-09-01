package com.workflowplatform.core.notification.infrastructure.transaction;

import com.workflowplatform.core.notification.application.port.in.ListNotificationChannelsUseCase;
import com.workflowplatform.core.notification.application.query.ListNotificationChannelsQuery;
import com.workflowplatform.core.notification.application.view.NotificationChannelPageView;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalListNotificationChannelsUseCase implements ListNotificationChannelsUseCase {
    private final ListNotificationChannelsUseCase delegate;
    public TransactionalListNotificationChannelsUseCase(ListNotificationChannelsUseCase delegate) { this.delegate = delegate; }
    @Override @Transactional(readOnly = true)
    public NotificationChannelPageView execute(ListNotificationChannelsQuery query) { return delegate.execute(query); }
}
