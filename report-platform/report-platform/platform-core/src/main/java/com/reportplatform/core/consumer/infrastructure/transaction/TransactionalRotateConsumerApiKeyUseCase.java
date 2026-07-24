package com.reportplatform.core.consumer.infrastructure.transaction;

import com.reportplatform.core.consumer.application.command.RotateConsumerApiKeyCommand;
import com.reportplatform.core.consumer.application.port.in.RotateConsumerApiKeyUseCase;
import com.reportplatform.core.consumer.application.view.ConsumerRegisteredView;

import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

public class TransactionalRotateConsumerApiKeyUseCase implements RotateConsumerApiKeyUseCase {
    private final RotateConsumerApiKeyUseCase delegate;
    public TransactionalRotateConsumerApiKeyUseCase(RotateConsumerApiKeyUseCase d) { this.delegate = Objects.requireNonNull(d); }
    @Override @Transactional
    public ConsumerRegisteredView execute(RotateConsumerApiKeyCommand c) { return delegate.execute(c); }
}
