package com.workflowplatform.core.incident.application.port.in;

import com.workflowplatform.core.incident.application.command.RetryIncidentCommand;
import com.workflowplatform.core.incident.application.view.RetryIncidentView;

public interface RetryIncidentUseCase {
    RetryIncidentView execute(RetryIncidentCommand input);
}
