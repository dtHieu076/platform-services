package com.workflowplatform.core.incident.infrastructure.transaction;

import com.workflowplatform.core.incident.application.command.BulkRetryIncidentCommand;
import com.workflowplatform.core.incident.application.port.in.BulkRetryIncidentUseCase;
import com.workflowplatform.core.incident.application.view.BulkRetryIncidentView;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalBulkRetryIncidentUseCase implements BulkRetryIncidentUseCase { private final BulkRetryIncidentUseCase delegate; public TransactionalBulkRetryIncidentUseCase(BulkRetryIncidentUseCase delegate){this.delegate=delegate;} @Transactional public BulkRetryIncidentView execute(BulkRetryIncidentCommand input){return delegate.execute(input);} }
