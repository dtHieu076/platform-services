package com.workflowplatform.core.processinstance.application.usecase;

import com.workflowplatform.core.processinstance.application.command.PreviewBulkTerminateProcessInstancesCommand;
import com.workflowplatform.core.processinstance.application.port.in.PreviewBulkTerminateProcessInstancesUseCase;
import com.workflowplatform.core.processinstance.application.view.BulkTerminatePreviewView;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class PreviewBulkTerminateProcessInstancesHandler
    implements PreviewBulkTerminateProcessInstancesUseCase {

  public BulkTerminatePreviewView execute(PreviewBulkTerminateProcessInstancesCommand input) {
    return new BulkTerminatePreviewView(0, false);
  }
}
