package com.workflowplatform.core.integration.application.port.in;

import com.workflowplatform.core.integration.application.command.UpdateServiceCommand;
import com.workflowplatform.core.integration.application.view.ServiceDetailView;

public interface UpdateServiceUseCase {
    ServiceDetailView execute(UpdateServiceCommand command);
}
