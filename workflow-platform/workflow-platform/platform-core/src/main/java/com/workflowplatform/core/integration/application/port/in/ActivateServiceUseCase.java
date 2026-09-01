package com.workflowplatform.core.integration.application.port.in;

import com.workflowplatform.core.integration.application.command.ActivateServiceCommand;
import com.workflowplatform.core.integration.application.view.ServiceDetailView;

public interface ActivateServiceUseCase {
    ServiceDetailView execute(ActivateServiceCommand command);
}
