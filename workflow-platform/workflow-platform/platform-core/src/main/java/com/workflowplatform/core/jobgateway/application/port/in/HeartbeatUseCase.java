package com.workflowplatform.core.jobgateway.application.port.in;

import com.workflowplatform.core.jobgateway.application.command.HeartbeatCommand;
import com.workflowplatform.core.jobgateway.application.view.HeartbeatView;

public interface HeartbeatUseCase {
    HeartbeatView execute(HeartbeatCommand command);
}
