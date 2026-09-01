package com.workflowplatform.core.incident.application.port.in;

import com.workflowplatform.core.incident.application.query.LookupIncidentsQuery;

public interface LookupIncidentsUseCase {
    java.util.List<com.workflowplatform.core.incident.application.view.IncidentLookupView> execute(LookupIncidentsQuery input);
}
