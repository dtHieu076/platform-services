package com.workflowplatform.core.notification.application.port.in;

import com.workflowplatform.core.notification.application.command.DeleteNotificationChannelCommand;
import com.workflowplatform.core.notification.application.view.*;

public interface DeleteNotificationChannelUseCase {
    Void execute(DeleteNotificationChannelCommand command);
}
