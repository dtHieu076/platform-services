package com.workflowplatform.core.shared.workflowengine.port;

import com.workflowplatform.core.shared.workflowengine.command.BroadcastWorkflowSignalCommand;
import com.workflowplatform.core.shared.workflowengine.command.PublishWorkflowMessageCommand;
import com.workflowplatform.core.shared.workflowengine.result.WorkflowMessageResult;

public interface WorkflowMessagePort {
    WorkflowMessageResult publish(PublishWorkflowMessageCommand command);
    void broadcast(BroadcastWorkflowSignalCommand command);
}
