package com.workflowplatform.core.identityaccess.user.application.port.out;

import java.util.Set;
import java.util.UUID;

public interface UserRoleRepositoryPort {
    Set<String> findRoleNamesByUserId(UUID userId);
    void replaceRoles(UUID userId, Set<String> roles);
    boolean hasRole(UUID userId, String roleName);
    long countActiveUsersWithRole(String roleName);
}
