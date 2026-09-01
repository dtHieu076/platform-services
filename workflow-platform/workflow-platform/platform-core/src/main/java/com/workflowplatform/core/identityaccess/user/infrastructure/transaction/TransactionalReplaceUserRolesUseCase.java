package com.workflowplatform.core.identityaccess.user.infrastructure.transaction;

import com.workflowplatform.core.identityaccess.user.application.port.in.ReplaceUserRolesUseCase;
import com.workflowplatform.core.identityaccess.user.application.command.ReplaceUserRolesCommand;
import com.workflowplatform.core.identityaccess.user.application.view.UserDetailView;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalReplaceUserRolesUseCase implements ReplaceUserRolesUseCase { private final ReplaceUserRolesUseCase delegate; public TransactionalReplaceUserRolesUseCase(ReplaceUserRolesUseCase delegate) { this.delegate=delegate; } @Transactional public UserDetailView execute(ReplaceUserRolesCommand command) { return delegate.execute(command); } }
