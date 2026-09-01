package com.workflowplatform.core.incident.application.port.out;

import com.workflowplatform.core.incident.application.query.*;
import com.workflowplatform.core.incident.application.view.*;
import java.util.*;

public interface IncidentQueryPort {
    IncidentPageView list(ListIncidentsQuery query);
    IncidentDetailView detail(GetIncidentByIdQuery query);
    List<IncidentLookupView> lookup(LookupIncidentsQuery query);
    int countMatching(ListIncidentsQuery query);
}
