package com.workflowplatform.core.notification.application.port.in;

import com.workflowplatform.core.notification.application.command.CreateNotificationChannelCommand;
import com.workflowplatform.core.notification.application.view.*;

public interface CreateNotificationChannelUseCase {
    NotificationChannelView execute(CreateNotificationChannelCommand command);
}
