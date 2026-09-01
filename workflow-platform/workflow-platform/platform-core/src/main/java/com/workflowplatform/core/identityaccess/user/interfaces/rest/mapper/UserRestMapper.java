package com.workflowplatform.core.identityaccess.user.interfaces.rest.mapper;

import com.workflowplatform.core.identityaccess.user.application.command.*; import com.workflowplatform.core.identityaccess.user.application.query.*; import com.workflowplatform.core.identityaccess.user.application.view.*; import com.workflowplatform.core.identityaccess.user.interfaces.rest.request.*; import com.workflowplatform.core.identityaccess.user.interfaces.rest.response.*; import java.util.*;

public final class UserRestMapper {
 public CreateUserCommand toCommand(CreateUserRequest r) { return new CreateUserCommand(r.email(), r.displayName(), r.roles(), r.teamScopeIds(), r.sendInvitation()); }
 public UpdateUserProfileCommand toCommand(UUID id, UpdateUserProfileRequest r) { return new UpdateUserProfileCommand(id, r.displayName()); }
 public ReplaceUserRolesCommand toCommand(UUID id, ReplaceUserRolesRequest r) { return new ReplaceUserRolesCommand(id, r.roles()); }
 public ReplaceUserTeamScopesCommand toCommand(UUID id, ReplaceUserTeamScopesRequest r) { return new ReplaceUserTeamScopesCommand(id, r.teamIds()); }
 public UserResponse toResponse(UserView v) { return new UserResponse(v.id(),v.email(),v.displayName(),v.roles(),v.teamScopeIds(),v.disabled(),v.createdAt(),v.updatedAt(),v.lastLoginAt()); }
 public UserDetailResponse toResponse(UserDetailView v) { return new UserDetailResponse(v.id(),v.email(),v.displayName(),v.roles(),v.teamScopeIds(),v.teamNames(),v.disabled(),v.createdAt(),v.updatedAt(),v.lastLoginAt()); }
 public UserPageResponse toResponse(UserPageView v) { return new UserPageResponse(v.items().stream().map(this::toResponse).toList(),v.totalItems(),v.page(),v.pageSize()); }
 public UserLookupResponse toResponse(UserLookupView v) { return new UserLookupResponse(v.id(),v.email(),v.displayName()); }
}
