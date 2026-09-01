package com.workflowplatform.core.incident.application.port.in;

import com.workflowplatform.core.incident.application.command.ExecuteBackgroundBulkRetryCommand;

public interface ExecuteBackgroundBulkRetryUseCase {
    java.lang.Void execute(ExecuteBackgroundBulkRetryCommand input);
}
