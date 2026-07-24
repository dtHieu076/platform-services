package com.reportplatform.core.incomingdata.infrastructure.transaction;

import com.reportplatform.core.incomingdata.application.command.ClaimIncomingDataCommand;
import com.reportplatform.core.incomingdata.application.port.in.ClaimIncomingDataUseCase;
import com.reportplatform.core.incomingdata.application.view.IncomingDataWithPayloadView;

import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

public class TransactionalClaimIncomingDataUseCase implements ClaimIncomingDataUseCase {
    private final ClaimIncomingDataUseCase delegate;
    public TransactionalClaimIncomingDataUseCase(ClaimIncomingDataUseCase d) { this.delegate = Objects.requireNonNull(d); }
    @Override @Transactional
    public IncomingDataWithPayloadView execute(ClaimIncomingDataCommand c) { return delegate.execute(c); }
}
