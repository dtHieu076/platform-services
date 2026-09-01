package com.workflowplatform.core.processinstance.application.port.in;

import com.workflowplatform.core.processinstance.application.command.SyncProcessInstanceVariableRecordCommand;
import com.workflowplatform.core.processinstance.application.view.ProcessInstanceVariableView;

public interface SyncProcessInstanceVariableRecordUseCase {
    ProcessInstanceVariableView execute(SyncProcessInstanceVariableRecordCommand input);
}
