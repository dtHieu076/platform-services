package com.workflowplatform.core.integration.application.port.in;

import com.workflowplatform.core.integration.application.command.RegisterServiceCommand;
import com.workflowplatform.core.integration.application.view.ServiceDetailView;

public interface RegisterServiceUseCase {
    ServiceDetailView execute(RegisterServiceCommand command);
}
