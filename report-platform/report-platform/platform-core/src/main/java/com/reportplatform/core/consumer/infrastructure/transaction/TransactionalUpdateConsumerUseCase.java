package com.reportplatform.core.consumer.infrastructure.transaction;

import com.reportplatform.core.consumer.application.command.UpdateConsumerCommand;
import com.reportplatform.core.consumer.application.port.in.UpdateConsumerUseCase;
import com.reportplatform.core.consumer.application.view.ConsumerView;

import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

public class TransactionalUpdateConsumerUseCase implements UpdateConsumerUseCase {
    private final UpdateConsumerUseCase delegate;
    public TransactionalUpdateConsumerUseCase(UpdateConsumerUseCase d) { this.delegate = Objects.requireNonNull(d); }
    @Override @Transactional
    public ConsumerView execute(UpdateConsumerCommand c) { return delegate.execute(c); }
}
