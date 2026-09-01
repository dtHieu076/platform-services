package com.workflowplatform.core.notification.application.usecase;

import com.workflowplatform.core.notification.application.command.DeleteWebhookSubscriptionCommand;
import com.workflowplatform.core.notification.application.port.in.DeleteWebhookSubscriptionUseCase;
import com.workflowplatform.core.notification.application.port.out.NotificationEnvironmentPort;
import com.workflowplatform.core.notification.application.port.out.WebhookSubscriptionRepositoryPort;

public final class DeleteWebhookSubscriptionHandler implements DeleteWebhookSubscriptionUseCase {
    private final WebhookSubscriptionRepositoryPort repository;
    private final NotificationEnvironmentPort environments;

    public DeleteWebhookSubscriptionHandler(WebhookSubscriptionRepositoryPort repository, NotificationEnvironmentPort environments) {
        this.repository = repository;
        this.environments = environments;
    }

    @Override
    public Void execute(DeleteWebhookSubscriptionCommand command) {
        environments.resolve(command.environment());
        repository.delete(command.webhookSubscriptionId());
        return null;
    }
}
