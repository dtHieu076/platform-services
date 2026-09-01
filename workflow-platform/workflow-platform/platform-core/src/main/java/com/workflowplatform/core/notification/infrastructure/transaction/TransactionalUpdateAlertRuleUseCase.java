package com.workflowplatform.core.notification.infrastructure.transaction;

import com.workflowplatform.core.notification.application.command.UpdateAlertRuleCommand;
import com.workflowplatform.core.notification.application.port.in.UpdateAlertRuleUseCase;
import com.workflowplatform.core.notification.application.view.*;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalUpdateAlertRuleUseCase implements UpdateAlertRuleUseCase {
    private final UpdateAlertRuleUseCase delegate;
    public TransactionalUpdateAlertRuleUseCase(UpdateAlertRuleUseCase delegate) { this.delegate = delegate; }
    @Override @Transactional
    public AlertRuleView execute(UpdateAlertRuleCommand command) { return delegate.execute(command); }
}
