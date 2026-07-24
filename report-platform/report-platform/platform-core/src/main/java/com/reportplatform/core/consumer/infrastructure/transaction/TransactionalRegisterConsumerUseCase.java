package com.reportplatform.core.consumer.infrastructure.transaction;

import com.reportplatform.core.consumer.application.command.RegisterConsumerCommand;
import com.reportplatform.core.consumer.application.port.in.RegisterConsumerUseCase;
import com.reportplatform.core.consumer.application.view.ConsumerRegisteredView;

import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

public class TransactionalRegisterConsumerUseCase implements RegisterConsumerUseCase {
    private final RegisterConsumerUseCase delegate;
    public TransactionalRegisterConsumerUseCase(RegisterConsumerUseCase d) { this.delegate = Objects.requireNonNull(d); }
    @Override @Transactional
    public ConsumerRegisteredView execute(RegisterConsumerCommand c) { return delegate.execute(c); }
}
