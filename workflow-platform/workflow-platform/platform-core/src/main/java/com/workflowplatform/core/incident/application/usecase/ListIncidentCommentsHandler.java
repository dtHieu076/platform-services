package com.workflowplatform.core.incident.application.usecase;

import com.workflowplatform.core.incident.application.port.in.ListIncidentCommentsUseCase;
import com.workflowplatform.core.incident.application.port.out.IncidentCommentQueryPort;
import com.workflowplatform.core.incident.application.query.ListIncidentCommentsQuery;
import com.workflowplatform.core.incident.application.view.IncidentCommentView;
import java.util.List;

public final class ListIncidentCommentsHandler implements ListIncidentCommentsUseCase { private final IncidentCommentQueryPort query; public ListIncidentCommentsHandler(IncidentCommentQueryPort query){this.query=query;} public List<IncidentCommentView> execute(ListIncidentCommentsQuery input){return query.list(input);} }
