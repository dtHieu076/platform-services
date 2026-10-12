package com.workflowplatform.core.identityaccess.user.service;

import com.workflowplatform.core.identityaccess.user.dto.request.CreateUserRequest;
import com.workflowplatform.core.identityaccess.user.dto.request.ReplaceUserRolesRequest;
import com.workflowplatform.core.identityaccess.user.dto.request.ReplaceUserTeamScopesRequest;
import com.workflowplatform.core.identityaccess.user.dto.request.UpdateMyProfileRequest;
import com.workflowplatform.core.identityaccess.user.dto.request.UpdateUserProfileRequest;
import com.workflowplatform.core.identityaccess.user.dto.response.UserDetailResponse;
import com.workflowplatform.core.identityaccess.user.dto.response.UserProfileResponse;
import java.util.UUID;

public interface UserCommandService {

  UserDetailResponse create(CreateUserRequest request);

  UserDetailResponse updateProfile(UUID userId, UpdateUserProfileRequest request);

  void disable(UUID userId, String reason);

  UserDetailResponse replaceRoles(UUID userId, ReplaceUserRolesRequest request);

  UserDetailResponse replaceTeamScopes(UUID userId, ReplaceUserTeamScopesRequest request);

  UserProfileResponse updateMyProfile(UUID userId, UpdateMyProfileRequest request);
}
