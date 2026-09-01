package com.workflowplatform.core.bpmnevent.application.port.in;

import com.workflowplatform.core.bpmnevent.application.command.PublishMessageCommand;
import com.workflowplatform.core.bpmnevent.application.view.PublishMessageView;

public interface PublishMessageUseCase {
    PublishMessageView execute(PublishMessageCommand command);
}
