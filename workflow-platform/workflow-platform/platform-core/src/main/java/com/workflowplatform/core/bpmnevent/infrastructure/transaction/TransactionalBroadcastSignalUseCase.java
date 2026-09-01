package com.workflowplatform.core.bpmnevent.infrastructure.transaction;

import com.workflowplatform.core.bpmnevent.application.command.BroadcastSignalCommand;
import com.workflowplatform.core.bpmnevent.application.port.in.BroadcastSignalUseCase;
import com.workflowplatform.core.bpmnevent.application.view.BroadcastSignalView;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalBroadcastSignalUseCase implements BroadcastSignalUseCase {
    private final BroadcastSignalUseCase delegate;

    public TransactionalBroadcastSignalUseCase(BroadcastSignalUseCase delegate) {
        this.delegate = delegate;
    }

    @Override
    @Transactional
    public BroadcastSignalView execute(BroadcastSignalCommand command) {
        return delegate.execute(command);
    }
}
