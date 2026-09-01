package com.workflowplatform.core.identityaccess.user.interfaces.rest.mapper;

import com.workflowplatform.core.identityaccess.user.application.command.*;
import com.workflowplatform.core.identityaccess.user.application.view.UserProfileView;
import com.workflowplatform.core.identityaccess.user.interfaces.rest.request.UpdateMyProfileRequest;
import com.workflowplatform.core.identityaccess.user.interfaces.rest.response.UserProfileResponse;
import java.util.UUID;

public final class UserProfileRestMapper { public UpdateMyProfileCommand toCommand(UUID id, UpdateMyProfileRequest r) { return new UpdateMyProfileCommand(id,r.displayName()); } public UserProfileResponse toResponse(UserProfileView v) { return new UserProfileResponse(v.id(),v.email(),v.displayName(),v.roles(),v.teamScopeIds(),v.lastLoginAt()); } }
