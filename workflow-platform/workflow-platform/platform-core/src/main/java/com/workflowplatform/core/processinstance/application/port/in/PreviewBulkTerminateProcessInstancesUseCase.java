package com.workflowplatform.core.processinstance.application.port.in;

import com.workflowplatform.core.processinstance.application.command.PreviewBulkTerminateProcessInstancesCommand;
import com.workflowplatform.core.processinstance.application.view.BulkTerminatePreviewView;

public interface PreviewBulkTerminateProcessInstancesUseCase {
    BulkTerminatePreviewView execute(PreviewBulkTerminateProcessInstancesCommand input);
}
