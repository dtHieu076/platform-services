package com.workflowplatform.core.notification.application.usecase;

import com.workflowplatform.core.notification.application.command.CreateWebhookSubscriptionCommand;
import com.workflowplatform.core.notification.application.mapper.WebhookSubscriptionViewMapper;
import com.workflowplatform.core.notification.application.port.in.CreateWebhookSubscriptionUseCase;
import com.workflowplatform.core.notification.application.port.out.NotificationEncryptionPort;
import com.workflowplatform.core.notification.application.port.out.NotificationEnvironmentPort;
import com.workflowplatform.core.notification.application.port.out.NotificationSecurityPort;
import com.workflowplatform.core.notification.application.port.out.NotificationTimePort;
import com.workflowplatform.core.notification.application.port.out.NotificationTokenGeneratorPort;
import com.workflowplatform.core.notification.application.port.out.WebhookSubscriptionRepositoryPort;
import com.workflowplatform.core.notification.application.view.WebhookSubscriptionView;
import com.workflowplatform.core.notification.domain.model.WebhookSubscription;
import com.workflowplatform.core.notification.domain.policy.WebhookSubscriptionPolicy;
import com.workflowplatform.core.notification.domain.valueobject.WebhookEventType;
import com.workflowplatform.core.notification.domain.valueobject.WebhookSecret;
import com.workflowplatform.core.notification.domain.valueobject.WebhookSubscriptionId;
import com.workflowplatform.core.notification.domain.valueobject.WebhookTargetUrl;
import java.util.UUID;

public final class CreateWebhookSubscriptionHandler implements CreateWebhookSubscriptionUseCase {
    private static final int SECRET_LENGTH = 32;
    private final WebhookSubscriptionRepositoryPort repository;
    private final NotificationEnvironmentPort environments;
    private final NotificationSecurityPort security;
    private final NotificationTokenGeneratorPort tokenGenerator;
    private final NotificationEncryptionPort encryption;
    private final NotificationTimePort time;
    private final WebhookSubscriptionPolicy policy;
    private final WebhookSubscriptionViewMapper mapper;

    public CreateWebhookSubscriptionHandler(WebhookSubscriptionRepositoryPort repository, NotificationEnvironmentPort environments,
            NotificationSecurityPort security, NotificationTokenGeneratorPort tokenGenerator, NotificationEncryptionPort encryption,
            NotificationTimePort time, WebhookSubscriptionPolicy policy, WebhookSubscriptionViewMapper mapper) {
        this.repository = repository;
        this.environments = environments;
        this.security = security;
        this.tokenGenerator = tokenGenerator;
        this.encryption = encryption;
        this.time = time;
        this.policy = policy;
        this.mapper = mapper;
    }

    @Override
    public WebhookSubscriptionView execute(CreateWebhookSubscriptionCommand command) {
        var env = environments.resolve(command.environment());
        var actor = security.currentActorId();
        var rawSecret = tokenGenerator.generateSecret(SECRET_LENGTH);
        var subscription = new WebhookSubscription(
                WebhookSubscriptionId.of(UUID.randomUUID()),
                env,
                WebhookTargetUrl.of(command.targetUrl()),
                command.eventTypes().stream().map(WebhookEventType::of).toList(),
                command.description(),
                command.scopeProcessDefinitionId(),
                WebhookSecret.encrypted(encryption.encrypt(rawSecret)),
                true,
                actor,
                time.now(),
                time.now());
        policy.validate(subscription);
        return mapper.toView(repository.save(subscription));
    }
}
