package com.workflowplatform.core.notification.application.port.in;

import com.workflowplatform.core.notification.application.command.DeleteAlertRuleCommand;
import com.workflowplatform.core.notification.application.view.*;

public interface DeleteAlertRuleUseCase {
    Void execute(DeleteAlertRuleCommand command);
}
