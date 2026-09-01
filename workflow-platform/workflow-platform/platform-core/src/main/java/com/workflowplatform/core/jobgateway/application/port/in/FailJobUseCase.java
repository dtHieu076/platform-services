package com.workflowplatform.core.jobgateway.application.port.in;

import com.workflowplatform.core.jobgateway.application.command.FailJobCommand;
import com.workflowplatform.core.jobgateway.application.view.FailJobView;

public interface FailJobUseCase {
    FailJobView execute(FailJobCommand command);
}
