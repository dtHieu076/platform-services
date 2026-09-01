package com.workflowplatform.core.processinstance.application.usecase;

import com.workflowplatform.core.processinstance.application.command.PreviewBulkTerminateProcessInstancesCommand;
import com.workflowplatform.core.processinstance.application.port.in.PreviewBulkTerminateProcessInstancesUseCase;
import com.workflowplatform.core.processinstance.application.view.BulkTerminatePreviewView;

public final class PreviewBulkTerminateProcessInstancesHandler implements PreviewBulkTerminateProcessInstancesUseCase { public BulkTerminatePreviewView execute(PreviewBulkTerminateProcessInstancesCommand input) { return new BulkTerminatePreviewView(0, false); } }
