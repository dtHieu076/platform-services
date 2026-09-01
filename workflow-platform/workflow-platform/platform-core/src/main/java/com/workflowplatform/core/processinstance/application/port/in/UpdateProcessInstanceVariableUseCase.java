package com.workflowplatform.core.processinstance.application.port.in;

import com.workflowplatform.core.processinstance.application.command.UpdateProcessInstanceVariableCommand;
import com.workflowplatform.core.processinstance.application.view.VariableOverrideView;

public interface UpdateProcessInstanceVariableUseCase {
    VariableOverrideView execute(UpdateProcessInstanceVariableCommand input);
}
