package com.workflowplatform.core.user;

import com.workflowplatform.core.common.audit.AuditLogWriter;
import com.workflowplatform.core.common.exception.BusinessException;
import com.workflowplatform.core.common.exception.ErrorCode;
import com.workflowplatform.core.common.response.PageResponse;
import com.workflowplatform.core.infrastructure.security.AuthContextService;
import com.workflowplatform.core.processdefinition.ProcessDefinitionRepository;
import com.workflowplatform.core.user.dto.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;

/**
 * Service implementation for managing AdminUI user accounts.
 */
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
        // Step 1: Create the user entity with a random temporary password
        UserEntity entity = new UserEntity();
        entity.setEmail(request.getEmail());
        entity.setDisplayName(request.getDisplayName());
        entity.setPasswordHash(passwordEncoder.encode(UUID.randomUUID().toString()));
        entity.setStatus("active");
        entity = userRepository.save(entity);

        // Step 2: Assign the initial roles list, if provided
        if (request.getInitialRoles() != null) {
            for (String role : request.getInitialRoles()) {
                assignRole(entity.getId(), role);
            }
        }

        // Step 3: Write creation events to system audit trail
        auditLogWriter.write(null, "user.create", "user", entity.getId().toString(), entity.getEmail(), null,
                Map.of("email", entity.getEmail(), "initialRoles", String.valueOf(request.getInitialRoles())), null);

        return toResponse(entity);
    }

    @Override
    public PageResponse<UserResponse> list(Integer page, Integer pageSize, String search, UUID teamId) {
        // Step 1: Build the dynamic query specification excluding soft-deleted users
        Specification<UserEntity> spec = (root, query, cb) -> cb.isNull(root.get("deletedAt"));
        if (search != null && !search.isBlank()) {
            String pattern = "%" + search.toLowerCase() + "%";
            spec = spec.and((root, query, cb) -> cb.or(
                    cb.like(cb.lower(root.get("email")), pattern),
                    cb.like(cb.lower(root.get("displayName")), pattern)));
        }
        if (teamId != null) {
            List<UUID> userIds = userTeamScopeRepository.findUserIdsByTeamId(teamId);
            spec = spec.and((root, query, cb) -> root.get("id").in(userIds));
        }

        // Step 2: Execute query and map results
        var pageResult = userRepository.findAll(spec, PageRequest.of(page - 1, pageSize));
        return PageResponse.fromPage(pageResult, this::toResponse);
    }

    @Override
    public UserResponse getById(UUID id) {
        // Step 1: Load and return standard response DTO
        return toResponse(loadOrThrow(id));
    }

    @Override
    @Transactional
    public UserResponse update(UUID id, UpdateUserRequest request) {
        // Step 1: Load and update profile details
        UserEntity entity = loadOrThrow(id);
        if (request.getDisplayName() != null) {
            entity.setDisplayName(request.getDisplayName());
        }

        // Step 1.1: Map boolean disabled cờ to correct status string
        if (request.getDisabled() != null) {
            entity.setStatus(request.getDisabled() ? "disabled" : "active");
        }
        userRepository.save(entity);
        return toResponse(entity);
    }

    @Override
    @Transactional
    public void delete(UUID id) {
        // Step 1: Load the targeted user entity
        UserEntity entity = loadOrThrow(id);

        // Step 2: Guard against removing the sole owner of active processes
        List<String> orphanedProcesses = processDefinitionRepository.findNamesWhereSoleOwnerIsUser(id);
        if (!orphanedProcesses.isEmpty()) {
            throw BusinessException.of(ErrorCode.OWNER_TEAM_ORPHAN_RISK,
                    "User is the sole owner of process(es): " + orphanedProcesses + ". Reassign ownership first.");
        }

        // Step 3: Execute soft-deletion in database using Instant.now()
        entity.setDeletedAt(Instant.now());
        entity.setStatus("disabled");
        userRepository.save(entity);

        // Step 4: Write event into audit trail
        auditLogWriter.write(null, "user.disable", "user", id.toString(), entity.getEmail(),
                Map.of("status", "active"), Map.of("status", "disabled"), null);
    }

    @Override
    @Transactional
    public UserResponse updateRoles(UUID id, UpdateRolesRequest request) {
        // Step 1: Load the targeted user entity
        UserEntity entity = loadOrThrow(id);

        // Step 2: Enforce safety check to prevent admin locking themselves out
        var currentUser = authContextService.requireCurrentUser();
        boolean removingOwnAdmin = currentUser.getId().equals(id) && currentUser.hasRole("platform_admin")
                && !request.getRoles().contains("platform_admin");
        if (removingOwnAdmin) {
            throw BusinessException.of(ErrorCode.CANNOT_REVOKE_OWN_ADMIN_ROLE,
                    "Cannot revoke your own platform_admin role");
        }

        // Step 3: Rebuild user roles association list using getRoles()
        userRoleRepository.deleteByUserId(id);
        for (String roleName : request.getRoles()) {
            assignRole(id, roleName);
        }

        // Step 4: Write update events to audit trail using the correct
        // request.getRoles() method
        auditLogWriter.write(null, "user.role_grant", "user", id.toString(), entity.getEmail(), null,
                Map.of("roles", request.getRoles()), null);

        return toResponse(entity);
    }

    @Override
    @Transactional
    public UserResponse updateTeamScopes(UUID id, UpdateTeamScopesRequest request) {
        // Step 1: Load and verify user
        UserEntity entity = loadOrThrow(id);

        // Step 2: Rebuild user team scopes association list
        userTeamScopeRepository.deleteByUserId(id);
        for (UUID teamId : request.getTeamIds()) {
            UserTeamScopeEntity scope = new UserTeamScopeEntity();
            scope.setUserId(id);
            scope.setTeamId(teamId);
            userTeamScopeRepository.save(scope);
        }

        // Step 3: Write events to system audit trail
        auditLogWriter.write(null, "user.scope_grant", "user", id.toString(), entity.getEmail(), null,
                Map.of("teamIds", request.getTeamIds()), null);

        return toResponse(entity);
    }

    // ---------------------------------------------------------------------------------
    // Private helpers
    // ---------------------------------------------------------------------------------

    private void assignRole(UUID userId, String roleName) {
        // Step 1: Fetch role or throw validation error if missing
        RoleEntity role = roleRepository.findByName(roleName)
                .orElseThrow(() -> BusinessException.of(ErrorCode.VALIDATION_ERROR, "Unknown role: " + roleName));

        // Step 2: Map role name directly to resolve undefined method error
        UserRoleEntity userRole = new UserRoleEntity();
        userRole.setUserId(userId);
        userRole.setRoleName(role.getName());
        userRoleRepository.save(userRole);
    }

    private UserEntity loadOrThrow(UUID id) {
        // Step 1: Query user from repository or fail if soft-deleted
        return userRepository.findById(id)
                .filter(u -> u.getDeletedAt() == null)
                .orElseThrow(() -> BusinessException.of(ErrorCode.USER_NOT_FOUND, "User not found"));
    }

    private UserResponse toResponse(UserEntity entity) {
        // Step 1: Map fields from entity to standard response DTO
        UserResponse dto = new UserResponse();
        dto.setId(entity.getId());
        dto.setEmail(entity.getEmail());
        dto.setDisplayName(entity.getDisplayName());
        dto.setDisabled("disabled".equals(entity.getStatus()));

        // Step 1.1: Map sets and scopes safely into collection lists
        dto.setRoles(new ArrayList<>(userRoleRepository.findRoleNamesByUserId(entity.getId())));
        dto.setTeamScopeIds(new ArrayList<>(userTeamScopeRepository.findTeamIdsByUserId(entity.getId())));
        dto.setCreatedAt(entity.getCreatedAt());
        dto.setUpdatedAt(entity.getUpdatedAt());
        return dto;
    }
}