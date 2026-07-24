package com.reportplatform.core.incomingdata.infrastructure.transaction;

import com.reportplatform.core.incomingdata.application.command.MarkConsumedCommand;
import com.reportplatform.core.incomingdata.application.port.in.MarkConsumedUseCase;


import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

public class TransactionalMarkConsumedUseCase implements MarkConsumedUseCase {
    private final MarkConsumedUseCase delegate;
    public TransactionalMarkConsumedUseCase(MarkConsumedUseCase d) { this.delegate = Objects.requireNonNull(d); }
    @Override @Transactional
    public void execute(MarkConsumedCommand c) { delegate.execute(c); }
}
