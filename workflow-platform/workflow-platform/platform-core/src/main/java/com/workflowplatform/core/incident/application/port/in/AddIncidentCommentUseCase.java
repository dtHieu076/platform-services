package com.workflowplatform.core.incident.application.port.in;

import com.workflowplatform.core.incident.application.command.AddIncidentCommentCommand;
import com.workflowplatform.core.incident.application.view.IncidentCommentView;

public interface AddIncidentCommentUseCase {
    IncidentCommentView execute(AddIncidentCommentCommand input);
}
