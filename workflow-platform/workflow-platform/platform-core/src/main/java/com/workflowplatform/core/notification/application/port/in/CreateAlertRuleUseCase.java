package com.workflowplatform.core.notification.application.port.in;

import com.workflowplatform.core.notification.application.command.CreateAlertRuleCommand;
import com.workflowplatform.core.notification.application.view.*;

public interface CreateAlertRuleUseCase {
    AlertRuleView execute(CreateAlertRuleCommand command);
}
