package com.workflowplatform.core.processinstance.application.usecase;

import com.workflowplatform.core.processinstance.application.command.BulkTerminateProcessInstancesCommand;
import com.workflowplatform.core.processinstance.application.port.in.BulkTerminateProcessInstancesUseCase;
import com.workflowplatform.core.processinstance.application.port.out.BackgroundJobPort;
import com.workflowplatform.core.processinstance.application.view.BulkTerminateResultView;
import com.workflowplatform.core.processinstance.domain.policy.BulkTerminateProcessInstancePolicy;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class BulkTerminateProcessInstancesHandler implements BulkTerminateProcessInstancesUseCase {

  private final BackgroundJobPort jobs;
  private final BulkTerminateProcessInstancePolicy policy;

  public BulkTerminateResultView execute(BulkTerminateProcessInstancesCommand input) {
    policy.validate(0, Boolean.TRUE.equals(input.confirm()), input.reason());
    var jobId = jobs.enqueueBulkTerminate(input.environmentId(), input.reason(), input.actorId());
    return new BulkTerminateResultView("async", 0, null, jobId);
  }
}
