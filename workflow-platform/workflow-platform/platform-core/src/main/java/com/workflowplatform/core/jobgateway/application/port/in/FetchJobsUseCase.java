package com.workflowplatform.core.jobgateway.application.port.in;

import com.workflowplatform.core.jobgateway.application.command.FetchJobsCommand;
import com.workflowplatform.core.jobgateway.application.view.FetchJobsView;

public interface FetchJobsUseCase {
    FetchJobsView execute(FetchJobsCommand command);
}
