package com.workflowplatform.core.notification.infrastructure.transaction;

import com.workflowplatform.core.notification.application.command.DeleteNotificationChannelCommand;
import com.workflowplatform.core.notification.application.port.in.DeleteNotificationChannelUseCase;
import com.workflowplatform.core.notification.application.view.*;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalDeleteNotificationChannelUseCase implements DeleteNotificationChannelUseCase {
    private final DeleteNotificationChannelUseCase delegate;
    public TransactionalDeleteNotificationChannelUseCase(DeleteNotificationChannelUseCase delegate) { this.delegate = delegate; }
    @Override @Transactional
    public Void execute(DeleteNotificationChannelCommand command) { return delegate.execute(command); }
}
