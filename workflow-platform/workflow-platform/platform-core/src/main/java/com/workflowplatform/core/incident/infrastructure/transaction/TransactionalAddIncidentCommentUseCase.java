package com.workflowplatform.core.incident.infrastructure.transaction;

import com.workflowplatform.core.incident.application.command.AddIncidentCommentCommand;
import com.workflowplatform.core.incident.application.port.in.AddIncidentCommentUseCase;
import com.workflowplatform.core.incident.application.view.IncidentCommentView;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalAddIncidentCommentUseCase implements AddIncidentCommentUseCase { private final AddIncidentCommentUseCase delegate; public TransactionalAddIncidentCommentUseCase(AddIncidentCommentUseCase delegate){this.delegate=delegate;} @Transactional public IncidentCommentView execute(AddIncidentCommentCommand input){return delegate.execute(input);} }
