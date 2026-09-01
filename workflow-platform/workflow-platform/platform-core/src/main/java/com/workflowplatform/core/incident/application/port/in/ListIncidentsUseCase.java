package com.workflowplatform.core.incident.application.port.in;

import com.workflowplatform.core.incident.application.query.ListIncidentsQuery;
import com.workflowplatform.core.incident.application.view.IncidentPageView;

public interface ListIncidentsUseCase {
    IncidentPageView execute(ListIncidentsQuery input);
}
