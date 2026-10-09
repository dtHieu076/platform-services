package com.workflowplatform.core.incident.application.usecase;

import com.workflowplatform.core.incident.application.command.ExecuteBackgroundBulkRetryCommand;
import com.workflowplatform.core.incident.application.port.in.ExecuteBackgroundBulkRetryUseCase;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public final class ExecuteBackgroundBulkRetryHandler implements ExecuteBackgroundBulkRetryUseCase {
  public Void execute(ExecuteBackgroundBulkRetryCommand input) {
    return null;
  }
}
