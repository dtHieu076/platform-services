package com.workflowplatform.core.jobgateway.application.port.in;

import com.workflowplatform.core.jobgateway.application.command.RegisterWorkerCommand;
import com.workflowplatform.core.jobgateway.application.view.RegisterWorkerView;

public interface RegisterWorkerUseCase {
    RegisterWorkerView execute(RegisterWorkerCommand command);
}
