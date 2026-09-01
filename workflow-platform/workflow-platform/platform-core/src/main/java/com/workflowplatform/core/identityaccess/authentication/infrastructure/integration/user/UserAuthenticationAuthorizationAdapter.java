package com.workflowplatform.core.identityaccess.authentication.infrastructure.integration.user;

import com.workflowplatform.core.identityaccess.authentication.application.port.out.AuthenticationAuthorizationPort;
import com.workflowplatform.core.identityaccess.user.application.port.out.UserRoleRepositoryPort;
import com.workflowplatform.core.identityaccess.user.application.port.out.UserTeamScopeRepositoryPort;
import java.util.Set;
import java.util.UUID;

/**
 * Adapter triển khai AuthenticationAuthorizationPort, đóng vai trò cầu nối 
 * lấy dữ liệu phân quyền (Roles) và phạm vi nhóm (Team Scopes) của người dùng từ Module User.
 */
public final class UserAuthenticationAuthorizationAdapter implements AuthenticationAuthorizationPort {

    private final UserRoleRepositoryPort roles;
    private final UserTeamScopeRepositoryPort teamScopes;

    public UserAuthenticationAuthorizationAdapter(
            UserRoleRepositoryPort roles,
            UserTeamScopeRepositoryPort teamScopes
    ) {
        this.roles = roles;
        this.teamScopes = teamScopes;
    }

    /**
     * Lấy danh sách tên vai trò (Roles) thuộc sở hữu của người dùng.
     */
    @Override
    public Set<String> rolesOf(UUID userId) {
        if (userId == null) {
            return Set.of();
        }

        return roles.findRoleNamesByUserId(userId);
    }

    /**
     * Lấy danh sách ID các nhóm/đội ngũ (Team IDs) mà người dùng có quyền truy cập.
     */
    @Override
    public Set<UUID> teamIdsOf(UUID userId) {
        if (userId == null) {
            return Set.of();
        }

        return teamScopes.findTeamIdsByUserId(userId);
    }
}