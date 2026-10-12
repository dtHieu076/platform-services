package com.workflowplatform.core.identityaccess.user.service.impl;

import com.workflowplatform.core.identityaccess.user.dto.request.CreateUserRequest;
import com.workflowplatform.core.identityaccess.user.dto.request.ReplaceUserRolesRequest;
import com.workflowplatform.core.identityaccess.user.dto.request.ReplaceUserTeamScopesRequest;
import com.workflowplatform.core.identityaccess.user.dto.request.UpdateMyProfileRequest;
import com.workflowplatform.core.identityaccess.user.dto.request.UpdateUserProfileRequest;
import com.workflowplatform.core.identityaccess.user.dto.response.UserDetailResponse;
import com.workflowplatform.core.identityaccess.user.dto.response.UserProfileResponse;
import com.workflowplatform.core.identityaccess.user.entity.UserEntity;
import com.workflowplatform.core.identityaccess.user.entity.UserRoleEntity;
import com.workflowplatform.core.identityaccess.user.entity.UserTeamScopeEntity;
import com.workflowplatform.core.identityaccess.user.integration.PasswordHashPort;
import com.workflowplatform.core.identityaccess.user.integration.RoleCatalogPort;
import com.workflowplatform.core.identityaccess.user.integration.TeamCatalogPort;
import com.workflowplatform.core.identityaccess.user.integration.UserAuditPort;
import com.workflowplatform.core.identityaccess.user.integration.UserInvitationPort;
import com.workflowplatform.core.identityaccess.user.integration.UserOwnershipGuardPort;
import com.workflowplatform.core.identityaccess.user.mapper.UserMapper;
import com.workflowplatform.core.identityaccess.user.policy.UserDisablePolicy;
import com.workflowplatform.core.identityaccess.user.policy.UserRolePolicy;
import com.workflowplatform.core.identityaccess.user.policy.UserTeamScopePolicy;
import com.workflowplatform.core.identityaccess.user.repository.UserRepository;
import com.workflowplatform.core.identityaccess.user.repository.UserRoleRepository;
import com.workflowplatform.core.identityaccess.user.repository.UserTeamScopeRepository;
import com.workflowplatform.core.identityaccess.user.service.UserCommandService;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.port.ClockPort;
import com.workflowplatform.core.shared.security.ActorContextPort;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class UserCommandServiceImpl implements UserCommandService {

  private final UserRepository users;
  private final UserRoleRepository roles;
  private final UserTeamScopeRepository scopes;

  private final RoleCatalogPort roleCatalog;
  private final TeamCatalogPort teamCatalog;
  private final PasswordHashPort passwordHash;
  private final UserAuditPort audit;
  private final UserInvitationPort invitation;
  private final UserOwnershipGuardPort ownershipGuard;

  private final UserDisablePolicy disablePolicy;
  private final UserRolePolicy rolePolicy;
  private final UserTeamScopePolicy scopePolicy;

  private final ActorContextPort actorContext;
  private final ClockPort clock;

  // ============================================================
  // 1. CREATE
  // ============================================================

  @Override
  public UserDetailResponse create(CreateUserRequest request) {
    String normalizedEmail = request.email().trim().toLowerCase();
    if (users.existsByEmail(normalizedEmail)) {
      throw BusinessException.of(ErrorCode.EMAIL_ALREADY_EXISTS, "Email đã tồn tại");
    }
    if (request.roles().isEmpty()) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "Phải có ít nhất 1 vai trò");
    }
    if (!roleCatalog.allRolesExist(request.roles())) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "UNKNOWN_ROLE");
    }
    if (!teamCatalog.allTeamsExist(request.teamScopeIds())) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "UNKNOWN_TEAM_SCOPE");
    }

    String tempPassword = passwordHash.generateTemporaryPassword();

    UserEntity saved =
        users.save(
            UserEntity.createNew(
                request.email(), request.displayName(), passwordHash.hash(tempPassword)));

    roles.replaceRoles(saved.getId(), request.roles());
    scopes.replaceTeamScopes(saved.getId(), request.teamScopeIds());

    audit.userCreated(actorContext.requireCurrentActor().id(), saved.getId(), saved.getEmail());

    if (request.sendInvitation()) {
      invitation.sendInvitation(saved.getId(), saved.getEmail());
    }

    return UserMapper.toDetail(saved, request.roles(), request.teamScopeIds(), Map.of());
  }

  // ============================================================
  // 2. UPDATE PROFILE
  // ============================================================

  @Override
  public UserDetailResponse updateProfile(UUID userId, UpdateUserProfileRequest request) {
    UserEntity user = loadOrThrow(userId);
    user.updateProfile(request.displayName());
    UserEntity saved = users.save(user);

    audit.userProfileUpdated(
        actorContext.requireCurrentActor().id(), saved.getId(), saved.getDisplayName());

    return UserMapper.toDetail(
        saved,
        roles.findRoleNamesByUserId(saved.getId()),
        scopes.findTeamIdsByUserId(saved.getId()),
        Map.of());
  }

  // ============================================================
  // 3. DISABLE
  // ============================================================

  @Override
  public void disable(UUID userId, String reason) {
    UserEntity user = loadOrThrow(userId);
    UUID actorId = actorContext.requireCurrentActor().id();

    boolean lastAdmin =
        roles.hasRole(userId, "platform_admin")
            && roles.countActiveUsersWithRole("platform_admin") <= 1;
    disablePolicy.validate(
        actorId, userId, lastAdmin, ownershipGuard.ownsActiveProcessDefinition(userId));

    user.disable(clock.now());
    users.save(user);
    audit.userDisabled(actorId, userId, reason);
  }

  // ============================================================
  // 4. REPLACE ROLES
  // ============================================================

  @Override
  public UserDetailResponse replaceRoles(UUID userId, ReplaceUserRolesRequest request) {
    UserEntity user = loadOrThrow(userId);
    UUID actorId = actorContext.requireCurrentActor().id();

    if (!roleCatalog.allRolesExist(request.roles())) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "UNKNOWN_ROLE");
    }

    Set<String> before = roles.findRoleNamesByUserId(userId);
    boolean lastAdmin =
        before.contains("platform_admin") && roles.countActiveUsersWithRole("platform_admin") <= 1;

    rolePolicy.validateReplaceRoles(actorId, userId, before, request.roles(), lastAdmin);

    replaceRoleRows(userId, request.roles());
    audit.userRolesReplaced(actorId, userId, before, request.roles());

    return UserMapper.toDetail(user, request.roles(), scopes.findTeamIdsByUserId(userId), Map.of());
  }

  private void replaceRoleRows(UUID userId, Set<String> roleNames) {
    roles.deleteByUserId(userId);
    roleNames.forEach(r -> roles.save(UserRoleEntity.create(userId, r)));
  }

  // ============================================================
  // 5. REPLACE TEAM SCOPES
  // ============================================================

  @Override
  public UserDetailResponse replaceTeamScopes(UUID userId, ReplaceUserTeamScopesRequest request) {
    UserEntity user = loadOrThrow(userId);
    UUID actorId = actorContext.requireCurrentActor().id();

    scopePolicy.validateReplaceScopes(
        request.teamIds(), teamCatalog.allTeamsExist(request.teamIds()));

    Set<UUID> before = scopes.findTeamIdsByUserId(userId);
    scopes.deleteByUserId(userId);
    request.teamIds().forEach(t -> scopes.save(UserTeamScopeEntity.create(userId, t)));

    audit.userTeamScopesReplaced(actorId, userId, before, request.teamIds());

    return UserMapper.toDetail(
        user, roles.findRoleNamesByUserId(userId), request.teamIds(), Map.of());
  }

  // ============================================================
  // 6. UPDATE MY PROFILE
  // ============================================================

  @Override
  public UserProfileResponse updateMyProfile(UUID userId, UpdateMyProfileRequest request) {
    UserEntity user = loadOrThrow(userId);
    user.updateProfile(request.displayName());
    UserEntity saved = users.save(user);

    audit.userProfileUpdated(userId, userId, saved.getDisplayName());

    return UserMapper.toProfile(
        saved, roles.findRoleNamesByUserId(userId), scopes.findTeamIdsByUserId(userId));
  }

  // ============================================================
  // PRIVATE
  // ============================================================

  private UserEntity loadOrThrow(UUID userId) {
    return users
        .findById(userId)
        .orElseThrow(
            () -> BusinessException.of(ErrorCode.USER_NOT_FOUND, "Không tìm thấy người dùng"));
  }
}
