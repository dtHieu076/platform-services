package com.workflowplatform.core.incident.application.port.in;

import com.workflowplatform.core.incident.application.query.ListIncidentCommentsQuery;

public interface ListIncidentCommentsUseCase {
    java.util.List<com.workflowplatform.core.incident.application.view.IncidentCommentView> execute(ListIncidentCommentsQuery input);
}
