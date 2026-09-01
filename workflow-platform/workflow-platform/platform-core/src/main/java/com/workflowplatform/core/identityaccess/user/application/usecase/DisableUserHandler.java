package com.workflowplatform.core.identityaccess.user.application.usecase;

import com.workflowplatform.core.identityaccess.user.application.command.DisableUserCommand;
import com.workflowplatform.core.identityaccess.user.application.port.in.DisableUserUseCase;
import com.workflowplatform.core.identityaccess.user.application.port.out.*;
import com.workflowplatform.core.identityaccess.user.domain.model.UserAccount;
import com.workflowplatform.core.identityaccess.user.domain.policy.UserDisablePolicy;
import com.workflowplatform.core.identityaccess.user.domain.valueobject.UserId;
import java.time.Clock;

public final class DisableUserHandler implements DisableUserUseCase {
    private final UserAccountRepositoryPort accounts; private final UserRoleRepositoryPort roles; private final UserOwnershipGuardPort ownershipGuard; private final CurrentUserPort currentUser; private final UserAuditPort audit; private final UserDisablePolicy policy; private final Clock clock;
    public DisableUserHandler(UserAccountRepositoryPort accounts, UserRoleRepositoryPort roles, UserOwnershipGuardPort ownershipGuard, CurrentUserPort currentUser, UserAuditPort audit, UserDisablePolicy policy, Clock clock) { this.accounts=accounts; this.roles=roles; this.ownershipGuard=ownershipGuard; this.currentUser=currentUser; this.audit=audit; this.policy=policy; this.clock=clock; }
    public Void execute(DisableUserCommand command) { UserAccount user = accounts.findById(command.userId()).orElseThrow(); boolean lastAdmin = roles.hasRole(command.userId(), "platform_admin") && roles.countActiveUsersWithRole("platform_admin") <= 1; policy.validate(UserId.of(currentUser.currentUserId()), UserId.of(command.userId()), lastAdmin, ownershipGuard.ownsActiveProcessDefinition(command.userId())); accounts.save(user.disable(clock.instant())); audit.userDisabled(currentUser.currentUserId(), command.userId(), command.reason()); return null; }
}
