package com.workflowplatform.core.notification.infrastructure.transaction;

import com.workflowplatform.core.notification.application.command.CreateAlertRuleCommand;
import com.workflowplatform.core.notification.application.port.in.CreateAlertRuleUseCase;
import com.workflowplatform.core.notification.application.view.*;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalCreateAlertRuleUseCase implements CreateAlertRuleUseCase {
    private final CreateAlertRuleUseCase delegate;
    public TransactionalCreateAlertRuleUseCase(CreateAlertRuleUseCase delegate) { this.delegate = delegate; }
    @Override @Transactional
    public AlertRuleView execute(CreateAlertRuleCommand command) { return delegate.execute(command); }
}
