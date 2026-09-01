package com.workflowplatform.core.incident.application.port.in;

import com.workflowplatform.core.incident.application.command.BulkRetryIncidentCommand;
import com.workflowplatform.core.incident.application.view.BulkRetryIncidentView;

public interface BulkRetryIncidentUseCase {
    BulkRetryIncidentView execute(BulkRetryIncidentCommand input);
}
