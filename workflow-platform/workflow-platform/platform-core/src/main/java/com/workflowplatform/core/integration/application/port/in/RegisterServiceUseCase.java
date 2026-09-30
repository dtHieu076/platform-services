package com.workflowplatform.core.integration.application.port.in;

import com.workflowplatform.core.integration.application.command.RegisterServiceCommand;
import com.workflowplatform.core.integration.application.view.ServiceView;

public interface RegisterServiceUseCase {

    ServiceView execute(RegisterServiceCommand command);
}