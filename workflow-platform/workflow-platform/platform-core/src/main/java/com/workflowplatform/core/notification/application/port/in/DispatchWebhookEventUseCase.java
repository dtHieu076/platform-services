package com.workflowplatform.core.notification.application.port.in;

import com.workflowplatform.core.notification.application.command.DispatchWebhookEventCommand;
import com.workflowplatform.core.notification.application.view.*;

public interface DispatchWebhookEventUseCase {
    Void execute(DispatchWebhookEventCommand command);
}
