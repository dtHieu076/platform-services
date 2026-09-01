package com.workflowplatform.core.notification.application.usecase;

import com.workflowplatform.core.notification.application.command.DeleteAlertRuleCommand;
import com.workflowplatform.core.notification.application.port.in.DeleteAlertRuleUseCase;
import com.workflowplatform.core.notification.application.port.out.AlertRuleRepositoryPort;
import com.workflowplatform.core.notification.application.port.out.NotificationEnvironmentPort;

public final class DeleteAlertRuleHandler implements DeleteAlertRuleUseCase {
    private final AlertRuleRepositoryPort repository; private final NotificationEnvironmentPort environments;
    public DeleteAlertRuleHandler(AlertRuleRepositoryPort repository, NotificationEnvironmentPort environments) { this.repository=repository; this.environments=environments; }
    public Void execute(DeleteAlertRuleCommand command) { environments.resolve(command.environment()); repository.delete(command.alertRuleId()); return null; }
}
