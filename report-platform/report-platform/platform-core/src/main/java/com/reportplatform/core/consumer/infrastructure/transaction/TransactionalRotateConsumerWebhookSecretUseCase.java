package com.reportplatform.core.consumer.infrastructure.transaction;

import com.reportplatform.core.consumer.application.command.RotateConsumerWebhookSecretCommand;
import com.reportplatform.core.consumer.application.port.in.RotateConsumerWebhookSecretUseCase;
import com.reportplatform.core.consumer.application.view.WebhookSecretRotatedView;

import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

public class TransactionalRotateConsumerWebhookSecretUseCase implements RotateConsumerWebhookSecretUseCase {
    private final RotateConsumerWebhookSecretUseCase delegate;
    public TransactionalRotateConsumerWebhookSecretUseCase(RotateConsumerWebhookSecretUseCase d) { this.delegate = Objects.requireNonNull(d); }
    @Override @Transactional
    public WebhookSecretRotatedView execute(RotateConsumerWebhookSecretCommand c) { return delegate.execute(c); }
}
