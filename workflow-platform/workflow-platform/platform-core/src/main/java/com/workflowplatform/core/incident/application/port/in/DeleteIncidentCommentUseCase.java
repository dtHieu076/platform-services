package com.workflowplatform.core.incident.application.port.in;

import com.workflowplatform.core.incident.application.command.DeleteIncidentCommentCommand;

public interface DeleteIncidentCommentUseCase {
    java.lang.Void execute(DeleteIncidentCommentCommand input);
}
