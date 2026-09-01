package com.workflowplatform.core.integration.application.port.in;

import com.workflowplatform.core.integration.application.command.DeactivateServiceCommand;
import com.workflowplatform.core.integration.application.view.ServiceDetailView;

public interface DeactivateServiceUseCase {
    ServiceDetailView execute(DeactivateServiceCommand command);
}
