package com.workflowplatform.core.notification.application.usecase;

import com.workflowplatform.core.notification.application.command.DeleteNotificationChannelCommand;
import com.workflowplatform.core.notification.application.port.in.DeleteNotificationChannelUseCase;
import com.workflowplatform.core.notification.application.port.out.NotificationChannelRepositoryPort;
import com.workflowplatform.core.notification.application.port.out.NotificationEnvironmentPort;

public final class DeleteNotificationChannelHandler implements DeleteNotificationChannelUseCase {
    private final NotificationChannelRepositoryPort repository; private final NotificationEnvironmentPort environments;
    public DeleteNotificationChannelHandler(NotificationChannelRepositoryPort repository, NotificationEnvironmentPort environments) { this.repository=repository; this.environments=environments; }
    public Void execute(DeleteNotificationChannelCommand command) { environments.resolve(command.environment()); repository.delete(command.notificationChannelId()); return null; }
}
