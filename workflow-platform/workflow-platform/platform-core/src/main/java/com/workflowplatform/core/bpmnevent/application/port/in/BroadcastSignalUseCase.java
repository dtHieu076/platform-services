package com.workflowplatform.core.bpmnevent.application.port.in;

import com.workflowplatform.core.bpmnevent.application.command.BroadcastSignalCommand;
import com.workflowplatform.core.bpmnevent.application.view.BroadcastSignalView;

public interface BroadcastSignalUseCase {
    BroadcastSignalView execute(BroadcastSignalCommand command);
}
