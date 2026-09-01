package com.workflowplatform.core.jobgateway.infrastructure.transaction;

import com.workflowplatform.core.jobgateway.application.command.HeartbeatCommand;
import com.workflowplatform.core.jobgateway.application.port.in.HeartbeatUseCase;
import com.workflowplatform.core.jobgateway.application.view.HeartbeatView;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalHeartbeatUseCase implements HeartbeatUseCase {
    private final HeartbeatUseCase delegate;
    public TransactionalHeartbeatUseCase(HeartbeatUseCase delegate) { this.delegate = delegate; }
    @Override @Transactional
    public HeartbeatView execute(HeartbeatCommand command) { return delegate.execute(command); }
}
