package com.workflowplatform.core.incident.application.usecase;

import com.workflowplatform.core.incident.application.port.in.ListIncidentsUseCase;
import com.workflowplatform.core.incident.application.port.out.IncidentQueryPort;
import com.workflowplatform.core.incident.application.query.ListIncidentsQuery;
import com.workflowplatform.core.incident.application.view.IncidentPageView;

public final class ListIncidentsHandler implements ListIncidentsUseCase { private final IncidentQueryPort query; public ListIncidentsHandler(IncidentQueryPort query){this.query=query;} public IncidentPageView execute(ListIncidentsQuery input){return query.list(input);} }
