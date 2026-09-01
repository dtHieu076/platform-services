package com.workflowplatform.core.notification.infrastructure.transaction;

import com.workflowplatform.core.notification.application.command.CreateNotificationChannelCommand;
import com.workflowplatform.core.notification.application.port.in.CreateNotificationChannelUseCase;
import com.workflowplatform.core.notification.application.view.*;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalCreateNotificationChannelUseCase implements CreateNotificationChannelUseCase {
    private final CreateNotificationChannelUseCase delegate;
    public TransactionalCreateNotificationChannelUseCase(CreateNotificationChannelUseCase delegate) { this.delegate = delegate; }
    @Override @Transactional
    public NotificationChannelView execute(CreateNotificationChannelCommand command) { return delegate.execute(command); }
}
