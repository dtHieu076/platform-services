package com.workflowplatform.core.processinstance.application.port.in;

import com.workflowplatform.core.processinstance.application.command.BulkTerminateProcessInstancesCommand;
import com.workflowplatform.core.processinstance.application.view.BulkTerminateResultView;

public interface BulkTerminateProcessInstancesUseCase {
    BulkTerminateResultView execute(BulkTerminateProcessInstancesCommand input);
}
