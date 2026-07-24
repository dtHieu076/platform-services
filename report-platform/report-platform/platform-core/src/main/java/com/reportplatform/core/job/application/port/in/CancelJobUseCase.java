package com.reportplatform.core.job.application.port.in;

import com.reportplatform.core.job.application.command.CancelJobCommand;
import com.reportplatform.core.job.application.view.JobStatusView;

public interface CancelJobUseCase {
    JobStatusView execute(CancelJobCommand command);
}
