package com.workflowplatform.core.notification.application.port.in;

import com.workflowplatform.core.notification.application.command.CreateWebhookSubscriptionCommand;
import com.workflowplatform.core.notification.application.view.*;

public interface CreateWebhookSubscriptionUseCase {
    WebhookSubscriptionView execute(CreateWebhookSubscriptionCommand command);
}
