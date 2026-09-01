package com.workflowplatform.core.identityaccess.authentication.infrastructure.transaction;

import com.workflowplatform.core.identityaccess.authentication.application.port.in.RefreshAuthenticationTokenUseCase;
import com.workflowplatform.core.identityaccess.authentication.application.command.RefreshAuthenticationTokenCommand;
import com.workflowplatform.core.identityaccess.authentication.application.view.TokenRefreshView;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalRefreshAuthenticationTokenUseCase implements RefreshAuthenticationTokenUseCase { private final RefreshAuthenticationTokenUseCase delegate; public TransactionalRefreshAuthenticationTokenUseCase(RefreshAuthenticationTokenUseCase delegate) { this.delegate=delegate; } @Transactional public TokenRefreshView execute(RefreshAuthenticationTokenCommand command) { return delegate.execute(command); } }
