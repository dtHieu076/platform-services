package com.workflowplatform.core.processinstance.application.port.in;

import com.workflowplatform.core.processinstance.application.command.MoveProcessInstanceTokenCommand;
import com.workflowplatform.core.processinstance.application.view.MoveTokenView;

public interface MoveProcessInstanceTokenUseCase {
    MoveTokenView execute(MoveProcessInstanceTokenCommand input);
}
