package com.reportplatform.core.consumer.application.port.in;

import com.reportplatform.core.consumer.application.command.RotateConsumerWebhookSecretCommand;
import com.reportplatform.core.consumer.application.view.WebhookSecretRotatedView;

public interface RotateConsumerWebhookSecretUseCase {
    WebhookSecretRotatedView execute(RotateConsumerWebhookSecretCommand command);
}
