package com.workflowplatform.core.incident.infrastructure.transaction;

import com.workflowplatform.core.incident.application.command.ExecuteBackgroundBulkRetryCommand;
import com.workflowplatform.core.incident.application.port.in.ExecuteBackgroundBulkRetryUseCase;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalExecuteBackgroundBulkRetryUseCase implements ExecuteBackgroundBulkRetryUseCase { private final ExecuteBackgroundBulkRetryUseCase delegate; public TransactionalExecuteBackgroundBulkRetryUseCase(ExecuteBackgroundBulkRetryUseCase delegate){this.delegate=delegate;} @Transactional public Void execute(ExecuteBackgroundBulkRetryCommand input){return delegate.execute(input);} }
