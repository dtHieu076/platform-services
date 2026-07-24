package com.workflowplatform.core.user;

import com.workflowplatform.core.common.response.PageResponse;
import com.workflowplatform.core.user.dto.CreateUserRequest;
import com.workflowplatform.core.user.dto.UpdateRolesRequest;
import com.workflowplatform.core.user.dto.UpdateTeamScopesRequest;
import com.workflowplatform.core.user.dto.UpdateUserRequest;
import com.workflowplatform.core.user.dto.UserResponse;

import java.util.UUID;

/**
 * Service contract for User account, role and scope use cases (UC-48, UC-49, UC-50).
 */
public interface UserService {

    // UC-48: create a new AdminUI user account
    UserResponse create(CreateUserRequest request);

    // UC-48: list user accounts with search and team filter
    PageResponse<UserResponse> list(Integer page, Integer pageSize, String search, UUID teamId);

    // UC-48: get a single user account
    UserResponse getById(UUID id);

    // UC-48: update user profile information
    UserResponse update(UUID id, UpdateUserRequest request);

    // UC-48: soft-delete/disable a user account, guarding against orphaned process ownership
    void delete(UUID id);

    // UC-49: assign one or more RBAC roles to a user
    UserResponse updateRoles(UUID id, UpdateRolesRequest request);

    // UC-50: restrict a user to specific team scope(s)
    UserResponse updateTeamScopes(UUID id, UpdateTeamScopesRequest request);
}
