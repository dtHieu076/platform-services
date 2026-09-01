package com.workflowplatform.core.processinstance.application.port.in;

import com.workflowplatform.core.processinstance.application.command.SyncProcessInstanceRecordCommand;
import com.workflowplatform.core.processinstance.application.view.ProcessInstanceView;

public interface SyncProcessInstanceRecordUseCase {
    ProcessInstanceView execute(SyncProcessInstanceRecordCommand input);
}
