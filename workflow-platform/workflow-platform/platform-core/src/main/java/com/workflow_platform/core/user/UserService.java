package com.workflow_platform.core.user;

import com.workflow_platform.core.user.dto.*;
import java.util.List;
import java.util.UUID;

public interface UserService {
    UserResponse createUser(CreateUserRequest request);
    List<UserResponse> listUsers(String status, UUID roleId, String search);
    UserResponse getUserById(UUID id);
    UserResponse updateUser(UUID id, UpdateUserRequest request);
    void deleteUser(UUID id);
    void updateRoles(UUID id, UpdateUserRolesRequest request);
    void updateTeamScopes(UUID id, UpdateUserTeamScopesRequest request);
    void configureSSO(ConfigureSsoRequest request);
    Object testSSOConnection();
}