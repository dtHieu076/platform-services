package com.reportplatform.core.consumer.infrastructure.transaction;

import com.reportplatform.core.consumer.application.command.DeactivateConsumerCommand;
import com.reportplatform.core.consumer.application.port.in.DeactivateConsumerUseCase;
import com.reportplatform.core.consumer.application.view.ConsumerView;

import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

public class TransactionalDeactivateConsumerUseCase implements DeactivateConsumerUseCase {
    private final DeactivateConsumerUseCase delegate;
    public TransactionalDeactivateConsumerUseCase(DeactivateConsumerUseCase d) { this.delegate = Objects.requireNonNull(d); }
    @Override @Transactional
    public ConsumerView execute(DeactivateConsumerCommand c) { return delegate.execute(c); }
}
