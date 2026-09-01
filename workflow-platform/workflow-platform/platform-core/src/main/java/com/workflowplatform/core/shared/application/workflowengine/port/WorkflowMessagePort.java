package com.workflowplatform.core.shared.application.workflowengine.port;

import com.workflowplatform.core.shared.application.workflowengine.command.BroadcastWorkflowSignalCommand;
import com.workflowplatform.core.shared.application.workflowengine.command.PublishWorkflowMessageCommand;
import com.workflowplatform.core.shared.application.workflowengine.result.WorkflowMessageResult;

public interface WorkflowMessagePort {
    WorkflowMessageResult publish(PublishWorkflowMessageCommand command);
    void broadcast(BroadcastWorkflowSignalCommand command);
}
