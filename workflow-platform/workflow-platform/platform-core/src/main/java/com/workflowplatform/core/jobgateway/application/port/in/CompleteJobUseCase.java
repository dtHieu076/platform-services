package com.workflowplatform.core.jobgateway.application.port.in;

import com.workflowplatform.core.jobgateway.application.command.CompleteJobCommand;
import com.workflowplatform.core.jobgateway.application.view.CompleteJobView;

public interface CompleteJobUseCase {
    CompleteJobView execute(CompleteJobCommand command);
}
