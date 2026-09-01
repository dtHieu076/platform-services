package com.workflowplatform.core.identityaccess.authentication.infrastructure.transaction;

import com.workflowplatform.core.identityaccess.authentication.application.port.in.CompleteSsoCallbackUseCase;
import com.workflowplatform.core.identityaccess.authentication.application.command.CompleteSsoCallbackCommand;
import com.workflowplatform.core.identityaccess.authentication.application.view.SsoCallbackView;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalCompleteSsoCallbackUseCase implements CompleteSsoCallbackUseCase { private final CompleteSsoCallbackUseCase delegate; public TransactionalCompleteSsoCallbackUseCase(CompleteSsoCallbackUseCase delegate) { this.delegate=delegate; } @Transactional public SsoCallbackView execute(CompleteSsoCallbackCommand command) { return delegate.execute(command); } }
