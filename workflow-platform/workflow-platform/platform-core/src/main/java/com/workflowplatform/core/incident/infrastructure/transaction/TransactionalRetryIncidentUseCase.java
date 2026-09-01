package com.workflowplatform.core.incident.infrastructure.transaction;

import com.workflowplatform.core.incident.application.command.RetryIncidentCommand;
import com.workflowplatform.core.incident.application.port.in.RetryIncidentUseCase;
import com.workflowplatform.core.incident.application.view.RetryIncidentView;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalRetryIncidentUseCase implements RetryIncidentUseCase { private final RetryIncidentUseCase delegate; public TransactionalRetryIncidentUseCase(RetryIncidentUseCase delegate){this.delegate=delegate;} @Transactional public RetryIncidentView execute(RetryIncidentCommand input){return delegate.execute(input);} }
