package com.workflowplatform.core.identityaccess.user.infrastructure.transaction;

import com.workflowplatform.core.identityaccess.user.application.port.in.ReplaceUserTeamScopesUseCase;
import com.workflowplatform.core.identityaccess.user.application.command.ReplaceUserTeamScopesCommand;
import com.workflowplatform.core.identityaccess.user.application.view.UserDetailView;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalReplaceUserTeamScopesUseCase implements ReplaceUserTeamScopesUseCase { private final ReplaceUserTeamScopesUseCase delegate; public TransactionalReplaceUserTeamScopesUseCase(ReplaceUserTeamScopesUseCase delegate) { this.delegate=delegate; } @Transactional public UserDetailView execute(ReplaceUserTeamScopesCommand command) { return delegate.execute(command); } }
