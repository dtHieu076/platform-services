package com.workflowplatform.core.notification.infrastructure.transaction;

import com.workflowplatform.core.notification.application.command.DeleteAlertRuleCommand;
import com.workflowplatform.core.notification.application.port.in.DeleteAlertRuleUseCase;
import com.workflowplatform.core.notification.application.view.*;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalDeleteAlertRuleUseCase implements DeleteAlertRuleUseCase {
    private final DeleteAlertRuleUseCase delegate;
    public TransactionalDeleteAlertRuleUseCase(DeleteAlertRuleUseCase delegate) { this.delegate = delegate; }
    @Override @Transactional
    public Void execute(DeleteAlertRuleCommand command) { return delegate.execute(command); }
}
