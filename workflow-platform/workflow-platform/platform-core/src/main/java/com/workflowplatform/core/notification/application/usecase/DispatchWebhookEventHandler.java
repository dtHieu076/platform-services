package com.workflowplatform.core.notification.application.usecase;

import com.workflowplatform.core.notification.application.command.DispatchWebhookEventCommand;
import com.workflowplatform.core.notification.application.port.in.DispatchWebhookEventUseCase;
import com.workflowplatform.core.notification.application.port.out.NotificationEncryptionPort;
import com.workflowplatform.core.notification.application.port.out.NotificationHttpDeliveryPort;
import com.workflowplatform.core.notification.application.port.out.NotificationSigningPort;
import com.workflowplatform.core.notification.application.port.out.NotificationTimePort;
import com.workflowplatform.core.notification.application.port.out.WebhookDeliveryLogRepositoryPort;
import com.workflowplatform.core.notification.application.port.out.WebhookSubscriptionRepositoryPort;
import com.workflowplatform.core.notification.domain.model.WebhookDeliveryAttempt;
import com.workflowplatform.core.notification.domain.model.WebhookDeliveryLog;
import com.workflowplatform.core.notification.domain.policy.WebhookDeliveryPolicy;
import com.workflowplatform.core.notification.domain.valueobject.NotificationPayload;
import com.workflowplatform.core.notification.domain.valueobject.WebhookDeliveryLogId;
import com.workflowplatform.core.notification.domain.valueobject.WebhookDeliveryStatus;
import com.workflowplatform.core.notification.domain.valueobject.WebhookEventType;
import java.util.UUID;

public final class DispatchWebhookEventHandler implements DispatchWebhookEventUseCase {
    private final WebhookSubscriptionRepositoryPort subscriptions;
    private final WebhookDeliveryLogRepositoryPort logs;
    private final NotificationEncryptionPort encryption;
    private final NotificationSigningPort signing;
    private final NotificationHttpDeliveryPort delivery;
    private final NotificationTimePort time;
    private final WebhookDeliveryPolicy policy;

    public DispatchWebhookEventHandler(WebhookSubscriptionRepositoryPort subscriptions, WebhookDeliveryLogRepositoryPort logs,
            NotificationEncryptionPort encryption, NotificationSigningPort signing, NotificationHttpDeliveryPort delivery,
            NotificationTimePort time, WebhookDeliveryPolicy policy) {
        this.subscriptions = subscriptions;
        this.logs = logs;
        this.encryption = encryption;
        this.signing = signing;
        this.delivery = delivery;
        this.time = time;
        this.policy = policy;
    }

    @Override
    public Void execute(DispatchWebhookEventCommand command) {
        var eventType = WebhookEventType.of(command.eventType());
        var payload = NotificationPayload.of(command.payload());
        for (var subscription : subscriptions.findActiveByEventType(command.environmentId(), command.eventType())) {
            var attempt = new WebhookDeliveryAttempt(subscription.targetUrl(), eventType, payload, 1);
            boolean success = false;
            String errorMessage = null;
            if (policy.canAttempt(attempt)) {
                try {
                    var secret = encryption.decrypt(subscription.secret().encryptedValue());
                    var signature = signing.sign(payload.value().toString(), secret);
                    success = delivery.deliver(attempt, signature);
                } catch (RuntimeException ex) {
                    errorMessage = ex.getMessage();
                }
            }
            logs.save(new WebhookDeliveryLog(WebhookDeliveryLogId.of(UUID.randomUUID()), command.environmentId(),
                    subscription.id(), eventType, payload, success ? WebhookDeliveryStatus.SUCCEEDED : WebhookDeliveryStatus.FAILED,
                    1, errorMessage, time.now()));
        }
        return null;
    }
}
