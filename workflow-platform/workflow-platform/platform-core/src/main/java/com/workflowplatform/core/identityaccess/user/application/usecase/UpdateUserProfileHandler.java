package com.workflowplatform.core.identityaccess.user.application.usecase;

import com.workflowplatform.core.identityaccess.user.application.command.UpdateUserProfileCommand;
import com.workflowplatform.core.identityaccess.user.application.mapper.UserViewMapper;
import com.workflowplatform.core.identityaccess.user.application.port.in.UpdateUserProfileUseCase;
import com.workflowplatform.core.identityaccess.user.application.port.out.*;
import com.workflowplatform.core.identityaccess.user.application.view.UserDetailView;
import com.workflowplatform.core.identityaccess.user.domain.model.UserAccount;
import java.time.Clock;
import java.util.Map;

public final class UpdateUserProfileHandler implements UpdateUserProfileUseCase {
    private final UserAccountRepositoryPort accounts; private final UserRoleRepositoryPort roles; private final UserTeamScopeRepositoryPort scopes; private final CurrentUserPort currentUser; private final UserAuditPort audit; private final UserViewMapper mapper; private final Clock clock;
    public UpdateUserProfileHandler(UserAccountRepositoryPort accounts, UserRoleRepositoryPort roles, UserTeamScopeRepositoryPort scopes, CurrentUserPort currentUser, UserAuditPort audit, UserViewMapper mapper, Clock clock) { this.accounts=accounts; this.roles=roles; this.scopes=scopes; this.currentUser=currentUser; this.audit=audit; this.mapper=mapper; this.clock=clock; }
    public UserDetailView execute(UpdateUserProfileCommand command) { UserAccount user = accounts.findById(command.userId()).orElseThrow(); UserAccount saved = accounts.save(user.updateProfile(command.displayName(), clock.instant())); audit.userProfileUpdated(currentUser.currentUserId(), saved.id().value(), saved.displayName().value()); return mapper.toDetail(saved, roles.findRoleNamesByUserId(saved.id().value()), scopes.findTeamIdsByUserId(saved.id().value()), Map.of()); }
}
