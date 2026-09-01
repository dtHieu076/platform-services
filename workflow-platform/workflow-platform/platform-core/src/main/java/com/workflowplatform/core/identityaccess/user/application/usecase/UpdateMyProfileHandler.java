package com.workflowplatform.core.identityaccess.user.application.usecase;

import com.workflowplatform.core.identityaccess.user.application.command.UpdateMyProfileCommand;
import com.workflowplatform.core.identityaccess.user.application.mapper.UserProfileViewMapper;
import com.workflowplatform.core.identityaccess.user.application.port.in.UpdateMyProfileUseCase;
import com.workflowplatform.core.identityaccess.user.application.port.out.*;
import com.workflowplatform.core.identityaccess.user.application.view.UserProfileView;
import java.time.Clock;

public final class UpdateMyProfileHandler implements UpdateMyProfileUseCase { private final UserAccountRepositoryPort accounts; private final UserRoleRepositoryPort roles; private final UserTeamScopeRepositoryPort scopes; private final UserAuditPort audit; private final UserProfileViewMapper mapper; private final Clock clock; public UpdateMyProfileHandler(UserAccountRepositoryPort accounts, UserRoleRepositoryPort roles, UserTeamScopeRepositoryPort scopes, UserAuditPort audit, UserProfileViewMapper mapper, Clock clock) { this.accounts=accounts; this.roles=roles; this.scopes=scopes; this.audit=audit; this.mapper=mapper; this.clock=clock; } public UserProfileView execute(UpdateMyProfileCommand command) { var saved=accounts.save(accounts.findById(command.userId()).orElseThrow().updateProfile(command.displayName(), clock.instant())); audit.userProfileUpdated(command.userId(), command.userId(), saved.displayName().value()); return mapper.toProfile(saved, roles.findRoleNamesByUserId(command.userId()), scopes.findTeamIdsByUserId(command.userId())); } }
