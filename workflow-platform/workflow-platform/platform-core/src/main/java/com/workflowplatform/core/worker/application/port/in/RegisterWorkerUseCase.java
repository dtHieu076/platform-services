package com.workflowplatform.core.worker.application.port.in;

import com.workflowplatform.core.worker.application.command.RegisterWorkerCommand;
import com.workflowplatform.core.worker.application.view.ActiveWorkerView;

public interface RegisterWorkerUseCase {
    ActiveWorkerView execute(RegisterWorkerCommand command);
}
