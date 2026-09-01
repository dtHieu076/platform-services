package com.workflowplatform.core.incident.infrastructure.transaction;

import com.workflowplatform.core.incident.application.command.ResolveIncidentCommand;
import com.workflowplatform.core.incident.application.port.in.ResolveIncidentUseCase;
import com.workflowplatform.core.incident.application.view.ResolveIncidentView;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalResolveIncidentUseCase implements ResolveIncidentUseCase { private final ResolveIncidentUseCase delegate; public TransactionalResolveIncidentUseCase(ResolveIncidentUseCase delegate){this.delegate=delegate;} @Transactional public ResolveIncidentView execute(ResolveIncidentCommand input){return delegate.execute(input);} }
