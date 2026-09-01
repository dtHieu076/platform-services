package com.workflowplatform.core.incident.application.port.in;

import com.workflowplatform.core.incident.application.query.GetIncidentByIdQuery;
import com.workflowplatform.core.incident.application.view.IncidentDetailView;

public interface GetIncidentByIdUseCase {
    IncidentDetailView execute(GetIncidentByIdQuery input);
}
