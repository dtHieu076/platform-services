package com.workflowplatform.core.notification.application.port.in;

import com.workflowplatform.core.notification.application.command.DeleteWebhookSubscriptionCommand;
import com.workflowplatform.core.notification.application.view.*;

public interface DeleteWebhookSubscriptionUseCase {
    Void execute(DeleteWebhookSubscriptionCommand command);
}
