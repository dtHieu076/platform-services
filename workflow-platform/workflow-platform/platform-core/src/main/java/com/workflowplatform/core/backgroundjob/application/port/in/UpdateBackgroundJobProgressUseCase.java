package com.workflowplatform.core.backgroundjob.application.port.in;

import com.workflowplatform.core.backgroundjob.application.command.UpdateBackgroundJobProgressCommand;
import com.workflowplatform.core.backgroundjob.application.result.BackgroundJobDetails;

public interface UpdateBackgroundJobProgressUseCase {
    BackgroundJobDetails execute(UpdateBackgroundJobProgressCommand input);
}
