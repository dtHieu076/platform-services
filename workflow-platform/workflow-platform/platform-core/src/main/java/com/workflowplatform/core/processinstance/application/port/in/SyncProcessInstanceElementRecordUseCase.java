package com.workflowplatform.core.processinstance.application.port.in;

import com.workflowplatform.core.processinstance.application.command.SyncProcessInstanceElementRecordCommand;
import com.workflowplatform.core.processinstance.application.view.ProcessInstanceElementView;

public interface SyncProcessInstanceElementRecordUseCase {
    ProcessInstanceElementView execute(SyncProcessInstanceElementRecordCommand input);
}
