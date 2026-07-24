package com.reportplatform.core.job.application.port.in;

import com.reportplatform.core.job.application.command.RetryJobCommand;
import com.reportplatform.core.job.application.view.JobStatusView;

public interface RetryJobUseCase {
    JobStatusView execute(RetryJobCommand command);
}
