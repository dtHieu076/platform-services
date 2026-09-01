package com.workflowplatform.core.backgroundjob.application.port.in;

import com.workflowplatform.core.backgroundjob.application.command.CreateBackgroundJobCommand;
import com.workflowplatform.core.backgroundjob.application.result.BackgroundJobReceipt;

public interface CreateBackgroundJobUseCase {
    BackgroundJobReceipt create(CreateBackgroundJobCommand command);
}
