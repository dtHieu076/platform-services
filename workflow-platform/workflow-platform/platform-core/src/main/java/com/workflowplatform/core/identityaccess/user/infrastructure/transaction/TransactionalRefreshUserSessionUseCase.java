package com.workflowplatform.core.identityaccess.user.infrastructure.transaction;

import com.workflowplatform.core.identityaccess.user.application.port.in.RefreshUserSessionUseCase;
import com.workflowplatform.core.identityaccess.user.application.command.RefreshUserSessionCommand;
import com.workflowplatform.core.identityaccess.user.application.view.SessionRefreshView;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalRefreshUserSessionUseCase implements RefreshUserSessionUseCase { private final RefreshUserSessionUseCase delegate; public TransactionalRefreshUserSessionUseCase(RefreshUserSessionUseCase delegate) { this.delegate=delegate; } @Transactional public SessionRefreshView execute(RefreshUserSessionCommand command) { return delegate.execute(command); } }
