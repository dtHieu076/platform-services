package com.workflowplatform.core.processinstance.infrastructure.transaction;

import com.workflowplatform.core.processinstance.application.port.in.MoveProcessInstanceTokenUseCase;
import com.workflowplatform.core.processinstance.application.command.MoveProcessInstanceTokenCommand;
import com.workflowplatform.core.processinstance.application.view.MoveTokenView;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalMoveProcessInstanceTokenUseCase implements MoveProcessInstanceTokenUseCase { private final MoveProcessInstanceTokenUseCase delegate; public TransactionalMoveProcessInstanceTokenUseCase(MoveProcessInstanceTokenUseCase delegate){this.delegate=delegate;} @Transactional public MoveTokenView execute(MoveProcessInstanceTokenCommand input){return delegate.execute(input);} }
