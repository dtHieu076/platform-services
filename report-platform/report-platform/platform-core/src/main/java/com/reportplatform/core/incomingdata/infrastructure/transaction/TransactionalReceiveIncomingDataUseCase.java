package com.reportplatform.core.incomingdata.infrastructure.transaction;

import com.reportplatform.core.incomingdata.application.command.ReceiveIncomingDataCommand;
import com.reportplatform.core.incomingdata.application.port.in.ReceiveIncomingDataUseCase;
import com.reportplatform.core.incomingdata.application.view.IncomingDataView;

import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

public class TransactionalReceiveIncomingDataUseCase implements ReceiveIncomingDataUseCase {
    private final ReceiveIncomingDataUseCase delegate;
    public TransactionalReceiveIncomingDataUseCase(ReceiveIncomingDataUseCase d) { this.delegate = Objects.requireNonNull(d); }
    @Override @Transactional
    public IncomingDataView execute(ReceiveIncomingDataCommand c) { return delegate.execute(c); }
}
