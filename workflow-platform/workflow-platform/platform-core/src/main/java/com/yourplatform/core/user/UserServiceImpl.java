package com.yourplatform.core.user;

import com.yourplatform.core.common.audit.AuditLogWriter;
import com.yourplatform.core.common.exception.BusinessException;
import com.yourplatform.core.common.exception.ErrorCode;
import com.yourplatform.core.common.response.PageResponse;
import com.yourplatform.core.infrastructure.security.AuthContextService;
import com.yourplatform.core.processdefinition.ProcessDefinitionRepository;
import com.yourplatform.core.user.dto.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.*;
import java.util.stream.Collectors;

/** Implements UC-48 (user CRUD), UC-49 (RBAC) and UC-50 (team scope). */
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final UserRoleRepository userRoleRepository;
    private final UserTeamScopeRepository userTeamScopeRepository;
    private final ProcessDefinitionRepository processDefinitionRepository;

    private final PasswordEncoder passwordEncoder;
    private final AuthContextService authContextService;
    private final AuditLogWriter auditLogWriter;

    @Override
    @Transactional
    public UserResponse create(CreateUserRequest request) {
        // Step 1: create the user with a random temporary password (local auth fallback, SSO is primary)
        UserEntity entity = new UserEntity();
        entity.setEmail(request.getEmail());
        entity.setDisplayName(request.getDisplayName());
        entity.setPasswordHash(passwordEncoder.encode(java.util.UUID.randomUUID().toString()));
        entity.setStatus("active");
        entity = userRepository.save(entity);

        // Step 2: assign the initial role, if given
        if (request.getInitialRole() != null) {
            assignRole(entity.getId(), request.getInitialRole());
        }

        // Step 3: audit log
        auditLogWriter.write(null, "user.create", "user", entity.getId().toString(), entity.getEmail(), null,
            Map.of("email", entity.getEmail(), "initialRole", String.valueOf(request.getInitialRole())), null);

        return toResponse(entity);
    }

    @Override
    public PageResponse<UserResponse> list(Integer page, Integer pageSize, String search, UUID teamId) {
        // Step 1: build the dynamic query specification
        Specification<UserEntity> spec = (root, query, cb) -> cb.isNull(root.get("deletedAt"));
        if (search != null && !search.isBlank()) {
            String pattern = "%" + search.toLowerCase() + "%";
            spec = spec.and((root, query, cb) - > cb.or(
                    cb.like(cb.lower(root.get("email")), pattern), cb.like(cb.lower(root.get("displayName")), pattern)));
        }
        if (teamId != null) {
            List<UUID> userIds = userTeamScopeRepository.findUserIdsByTeamId(teamId);
            spec = spec.and((root, query, cb) - > root.get("id").in(userIds));
        }

        // Step 2: execute and map
        var pageResult = userRepository.findAll(spec, PageRequest.of(page - 1, pageSize));
        return PageResponse.fromPage(pageResult, this::toResponse);
    }

    @Override
    public UserResponse getById(UUID id) {
        // Step 1: load or throw
        return toResponse(loadOrThrow(id));
    }

    @Override
    @Transactional
    public UserResponse update(UUID id, UpdateUserRequest request) {
        // Step 1: load and apply changes
        UserEntity entity = loadOrThrow(id);
        if (request.getDisplayName() != null) entity.setDisplayName(request.getDisplayName());
        if (request.getStatus() != null) entity.setStatus(request.getStatus());
        userRepository.save(entity);
        return toResponse(entity);
    }

    @Override
    @Transactional
    public void delete(UUID id) {
        // Step 1: load the user
        UserEntity entity = loadOrThrow(id);

        // Step 2: guard against removing the sole owner of any process definition
        List<String> orphanedProcesses = processDefinitionRepository.findNamesWhereSoleOwnerIsUser(id);
        if (!orphanedProcesses.isEmpty()) {
            throw BusinessException.of(ErrorCode.OWNER_TEAM_ORPHAN_RISK,
                "User is the sole owner of process(es): " + orphanedProcesses + ". Reassign ownership first.");
        }

        // Step 3: soft-delete
        entity.setDeletedAt(OffsetDateTime.now());
        entity.setStatus("disabled");
        userRepository.save(entity);

        // Step 4: audit log
        auditLogWriter.write(null, "user.disable", "user", id.toString(), entity.getEmail(),
            Map.of("status", "active"), Map.of("status", "disabled"), null);
    }

    @Override
    @Transactional
    public UserResponse updateRoles(UUID id, UpdateRolesRequest request) {
        // Step 1: load the user
        UserEntity entity = loadOrThrow(id);

        // Step 2: guard against a Platform Admin removing their own admin role
        var currentUser = authContextService.requireCurrentUser();
        boolean removingOwnAdmin = currentUser.getId().equals(id) && currentUser.hasRole("platform_admin")
        && !request.getRoleNames().contains("platform_admin");
        if (removingOwnAdmin) {
            throw BusinessException.of(ErrorCode.CANNOT_REVOKE_OWN_ADMIN_ROLE, "Cannot revoke your own platform_admin role");
        }

        // Step 3: replace the full role set
        userRoleRepository.deleteByUserId(id);
        for (String roleName : request.getRoleNames()) {
            assignRole(id, roleName);
        }

        // Step 4: audit log
        auditLogWriter.write(null, "user.role_grant", "user", id.toString(), entity.getEmail(), null,
            Map.of("roles", request.getRoleNames()), null);

        return toResponse(entity);
    }

    @Override
    @Transactional
    public UserResponse updateTeamScopes(UUID id, UpdateTeamScopesRequest request) {
        // Step 1: load the user
        UserEntity entity = loadOrThrow(id);

        // Step 2: replace the full team-scope set
        userTeamScopeRepository.deleteByUserId(id);
        for (UUID teamId : request.getTeamIds()) {
            UserTeamScopeEntity scope = new UserTeamScopeEntity();
            scope.setUserId(id);
            scope.setTeamId(teamId);
            userTeamScopeRepository.save(scope);
        }

        // Step 3: audit log
        auditLogWriter.write(null, "user.scope_grant", "user", id.toString(), entity.getEmail(), null,
            Map.of("teamIds", request.getTeamIds()), null);

        return toResponse(entity);
    }

    // ---------------------------------------------------------------------------------
    // Private helpers
    // ---------------------------------------------------------------------------------

    private void assignRole(UUID userId, String roleName) {
        RoleEntity role = roleRepository.findByName(roleName)
        .orElseThrow(() - > BusinessException.of(ErrorCode.VALIDATION_ERROR, "Unknown role: " + roleName));
        UserRoleEntity userRole = new UserRoleEntity();
        userRole.setUserId(userId);
        userRole.setRoleId(role.getId());
        userRoleRepository.save(userRole);
    }

    private UserEntity loadOrThrow(UUID id) {
        return userRepository.findById(id)
        .filter(u -> u.getDeletedAt() == null)
        .orElseThrow(() - > BusinessException.of(ErrorCode.USER_NOT_FOUND, "User not found"));
    }

    private UserResponse toResponse(UserEntity entity) {
        UserResponse dto = new UserResponse();
        dto.setId(entity.getId());
        dto.setEmail(entity.getEmail());
        dto.setDisplayName(entity.getDisplayName());
        dto.setStatus(entity.getStatus());
        dto.setRoles(userRoleRepository.findRoleNamesByUserId(entity.getId()));
        dto.setTeamIds(userTeamScopeRepository.findTeamIdsByUserId(entity.getId()));
        dto.setCreatedAt(entity.getCreatedAt());
        return dto;
    }
}
