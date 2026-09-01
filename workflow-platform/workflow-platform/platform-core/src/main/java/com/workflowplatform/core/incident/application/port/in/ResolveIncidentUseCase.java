package com.workflowplatform.core.incident.application.port.in;

import com.workflowplatform.core.incident.application.command.ResolveIncidentCommand;
import com.workflowplatform.core.incident.application.view.ResolveIncidentView;

public interface ResolveIncidentUseCase {
    ResolveIncidentView execute(ResolveIncidentCommand input);
}
