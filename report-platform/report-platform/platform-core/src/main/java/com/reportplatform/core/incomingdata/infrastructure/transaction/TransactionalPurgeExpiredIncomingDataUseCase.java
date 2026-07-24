package com.reportplatform.core.incomingdata.infrastructure.transaction;

import com.reportplatform.core.incomingdata.application.command.PurgeExpiredCommand;
import com.reportplatform.core.incomingdata.application.port.in.PurgeExpiredIncomingDataUseCase;
import com.reportplatform.core.incomingdata.application.view.PurgeResultView;

import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

public class TransactionalPurgeExpiredIncomingDataUseCase implements PurgeExpiredIncomingDataUseCase {
    private final PurgeExpiredIncomingDataUseCase delegate;
    public TransactionalPurgeExpiredIncomingDataUseCase(PurgeExpiredIncomingDataUseCase d) { this.delegate = Objects.requireNonNull(d); }
    @Override @Transactional
    public PurgeResultView execute(PurgeExpiredCommand c) { return delegate.execute(c); }
}
