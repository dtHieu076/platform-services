package com.workflowplatform.core.identityaccess.user.application.usecase;

import com.workflowplatform.core.identityaccess.user.application.command.GetMyProfileCommand;
import com.workflowplatform.core.identityaccess.user.application.mapper.UserProfileViewMapper;
import com.workflowplatform.core.identityaccess.user.application.port.in.GetMyProfileUseCase;
import com.workflowplatform.core.identityaccess.user.application.port.out.*;
import com.workflowplatform.core.identityaccess.user.application.view.UserProfileView;

public final class GetMyProfileHandler implements GetMyProfileUseCase { private final UserAccountRepositoryPort accounts; private final UserRoleRepositoryPort roles; private final UserTeamScopeRepositoryPort scopes; private final UserProfileViewMapper mapper; public GetMyProfileHandler(UserAccountRepositoryPort accounts, UserRoleRepositoryPort roles, UserTeamScopeRepositoryPort scopes, UserProfileViewMapper mapper) { this.accounts=accounts; this.roles=roles; this.scopes=scopes; this.mapper=mapper; } public UserProfileView execute(GetMyProfileCommand command) { var u=accounts.findById(command.userId()).orElseThrow(); return mapper.toProfile(u, roles.findRoleNamesByUserId(command.userId()), scopes.findTeamIdsByUserId(command.userId())); } }
