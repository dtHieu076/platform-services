package com.reportplatform.core.job.application.port.in;

import com.reportplatform.core.job.application.command.SubmitReportCommand;
import com.reportplatform.core.job.application.view.SubmitResultView;

public interface SubmitReportUseCase {
    SubmitResultView execute(SubmitReportCommand command);
}
