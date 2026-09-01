package com.workflowplatform.core.incident.infrastructure.transaction;

import com.workflowplatform.core.incident.application.command.DeleteIncidentCommentCommand;
import com.workflowplatform.core.incident.application.port.in.DeleteIncidentCommentUseCase;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalDeleteIncidentCommentUseCase implements DeleteIncidentCommentUseCase { private final DeleteIncidentCommentUseCase delegate; public TransactionalDeleteIncidentCommentUseCase(DeleteIncidentCommentUseCase delegate){this.delegate=delegate;} @Transactional public Void execute(DeleteIncidentCommentCommand input){return delegate.execute(input);} }
