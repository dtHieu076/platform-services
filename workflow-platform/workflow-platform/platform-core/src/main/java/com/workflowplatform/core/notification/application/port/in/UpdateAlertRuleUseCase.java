package com.workflowplatform.core.notification.application.port.in;

import com.workflowplatform.core.notification.application.command.UpdateAlertRuleCommand;
import com.workflowplatform.core.notification.application.view.*;

public interface UpdateAlertRuleUseCase {
    AlertRuleView execute(UpdateAlertRuleCommand command);
}
