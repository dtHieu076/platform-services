package com.workflowplatform.core.worker.application.port.in;

import com.workflowplatform.core.worker.application.command.RefreshWorkerHeartbeatCommand;
import com.workflowplatform.core.worker.application.view.WorkerHeartbeatView;

public interface RefreshWorkerHeartbeatUseCase {
    WorkerHeartbeatView execute(RefreshWorkerHeartbeatCommand command);
}
