package com.workflowplatform.core.identityaccess.user.service;

import com.workflowplatform.core.identityaccess.user.dto.PasswordContracts.AdminResetUserPasswordRequest;
import com.workflowplatform.core.identityaccess.user.dto.PasswordContracts.ChangeMyPasswordRequest;
import com.workflowplatform.core.identityaccess.user.dto.PasswordContracts.PasswordChangeResponse;
import com.workflowplatform.core.identityaccess.user.dto.PasswordContracts.PasswordResetResponse;
import com.workflowplatform.core.identityaccess.user.dto.UserContracts.CreateUserRequest;
import com.workflowplatform.core.identityaccess.user.dto.UserContracts.ReplaceUserRolesRequest;
import com.workflowplatform.core.identityaccess.user.dto.UserContracts.ReplaceUserTeamScopesRequest;
import com.workflowplatform.core.identityaccess.user.dto.UserContracts.UpdateProfileRequest;
import com.workflowplatform.core.identityaccess.user.dto.UserContracts.UserDetailResponse;
import com.workflowplatform.core.identityaccess.user.dto.UserContracts.UserProfileResponse;
import com.workflowplatform.core.identityaccess.user.entity.PasswordHistoryEntity;
import com.workflowplatform.core.identityaccess.user.entity.UserEntity;
import com.workflowplatform.core.identityaccess.user.integration.port.CatalogPort;
import com.workflowplatform.core.identityaccess.user.integration.port.UserAuditPort;
import com.workflowplatform.core.identityaccess.user.integration.port.UserExternalPort;
import com.workflowplatform.core.identityaccess.user.integration.port.UserSecurityPort;
import com.workflowplatform.core.identityaccess.user.mapper.UserMapper;
import com.workflowplatform.core.identityaccess.user.repository.PasswordHistoryRepository;
import com.workflowplatform.core.identityaccess.user.repository.UserRepository;
import com.workflowplatform.core.identityaccess.user.repository.UserRoleRepository;
import com.workflowplatform.core.identityaccess.user.repository.UserTeamScopeRepository;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.port.ClockPort;
import com.workflowplatform.core.shared.security.ActorContextPort;
import com.workflowplatform.core.shared.security.ActorPrincipal;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class UserCommandService {

    private static final String PLATFORM_ADMIN = "platform_admin";
    private static final String RESET_PRIVILEGE_ROLE = "user.password_reset";
    private static final int RESET_REASON_MIN_LENGTH = 10;
    private static final int HISTORY_WINDOW_LIMIT = 3;
    private static final int PASSWORD_MIN_LENGTH = 8;
    private static final Pattern HAS_UPPERCASE = Pattern.compile(".*[A-Z].*");
    private static final Pattern HAS_DIGIT = Pattern.compile(".*[0-9].*");
    private static final Pattern HAS_SPECIAL = Pattern.compile(".*[!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>\\/?].*");

    private final UserRepository users;
    private final UserRoleRepository roles;
    private final UserTeamScopeRepository scopes;
    private final PasswordHistoryRepository history;

    private final CatalogPort catalog;
    private final UserSecurityPort security;
    private final UserAuditPort audit;
    private final UserExternalPort external;

    private final ActorContextPort actorContext;
    private final ClockPort clock;

    // ============================================================
    // 1. CREATE USER
    // ============================================================

    public UserDetailResponse create(CreateUserRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        if (users.existsByEmail(normalizedEmail)) {
            throw BusinessException.of(ErrorCode.EMAIL_ALREADY_EXISTS, "Email đã tồn tại");
        }
        if (request.roles().isEmpty()) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "Phải có ít nhất 1 vai trò");
        }
        if (!catalog.allRolesExist(request.roles())) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "UNKNOWN_ROLE");
        }
        if (!catalog.allTeamsExist(request.teamScopeIds())) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "UNKNOWN_TEAM_SCOPE");
        }

        String tempPassword = security.generateTemporaryPassword();
        UserEntity saved = users.save(
                UserEntity.createNew(
                        request.email(), request.displayName(), security.hashPassword(tempPassword)));

        roles.replaceRoles(saved.getId(), request.roles());
        scopes.replaceTeamScopes(saved.getId(), request.teamScopeIds());

        audit.userCreated(actorContext.requireCurrentActor().id(), saved.getId(), saved.getEmail());

        if (request.sendInvitation()) {
            external.sendInvitation(saved.getId(), saved.getEmail());
        }

        return UserMapper.toDetail(saved, request.roles(), request.teamScopeIds(), Map.of());
    }

    // ============================================================
    // 2. UPDATE PROFILE (admin)
    // ============================================================

    public UserDetailResponse updateProfile(UUID userId, UpdateProfileRequest request) {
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
    // 3. DISABLE (admin)
    // ============================================================

    public void disable(UUID userId, String reason) {
        UserEntity user = loadOrThrow(userId);
        ActorPrincipal actor = actorContext.requireCurrentActor();
        UUID actorId = actor.id();

        if (actorId.equals(userId)) {
            throw BusinessException.of(ErrorCode.CANNOT_DISABLE_SELF, "CANNOT_DISABLE_SELF");
        }
        boolean lastAdmin = roles.hasRole(userId, PLATFORM_ADMIN)
                && roles.countActiveUsersWithRole(PLATFORM_ADMIN) <= 1;
        if (lastAdmin) {
            throw BusinessException.of(ErrorCode.CANNOT_REMOVE_LAST_ADMIN, "CANNOT_DISABLE_LAST_ADMIN");
        }
        if (external.ownsActiveProcessDefinition(userId)) {
            throw BusinessException.of(
                    ErrorCode.OWNER_TEAM_ORPHAN_RISK, "USER_OWNS_ACTIVE_PROCESS_DEFINITION");
        }

        user.disable(clock.now());
        users.save(user);
        audit.userDisabled(actorId, userId, reason);
    }

    // ============================================================
    // 4. REPLACE ROLES
    // ============================================================

    public UserDetailResponse replaceRoles(UUID userId, ReplaceUserRolesRequest request) {
        UserEntity user = loadOrThrow(userId);
        UUID actorId = actorContext.requireCurrentActor().id();

        if (!catalog.allRolesExist(request.roles())) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "UNKNOWN_ROLE");
        }

        Set<String> before = roles.findRoleNamesByUserId(userId);
        validateRoleReplacement(actorId, userId, before, request.roles());

        roles.replaceRoles(userId, request.roles());
        audit.userRolesReplaced(actorId, userId, before, request.roles());

        return UserMapper.toDetail(user, request.roles(), scopes.findTeamIdsByUserId(userId), Map.of());
    }

    // ============================================================
    // 5. REPLACE TEAM SCOPES
    // ============================================================

    public UserDetailResponse replaceTeamScopes(
            UUID userId, ReplaceUserTeamScopesRequest request) {
        UserEntity user = loadOrThrow(userId);
        UUID actorId = actorContext.requireCurrentActor().id();

        if (!catalog.allTeamsExist(request.teamIds())) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "UNKNOWN_TEAM_SCOPE");
        }

        Set<UUID> before = scopes.findTeamIdsByUserId(userId);
        scopes.replaceTeamScopes(userId, request.teamIds());

        audit.userTeamScopesReplaced(actorId, userId, before, request.teamIds());

        return UserMapper.toDetail(
                user, roles.findRoleNamesByUserId(userId), request.teamIds(), Map.of());
    }

    // ============================================================
    // 6. UPDATE MY PROFILE (self-service)
    // ============================================================

    public UserProfileResponse updateMyProfile(UpdateProfileRequest request) {
        UUID userId = requireCurrentUserId();
        UserEntity user = loadOrThrow(userId);
        user.updateProfile(request.displayName());
        UserEntity saved = users.save(user);

        audit.userProfileUpdated(userId, userId, saved.getDisplayName());

        return UserMapper.toProfile(
                saved, roles.findRoleNamesByUserId(userId), scopes.findTeamIdsByUserId(userId));
    }

    // ============================================================
    // 7. CHANGE MY PASSWORD
    // ============================================================

    public PasswordChangeResponse changeMyPassword(
            ChangeMyPasswordRequest request, String ip, String userAgent) {

        UUID userId = requireCurrentUserId();
        UserEntity user = loadOrThrow(userId);

        if (!user.hasLocalPassword()) {
            throw BusinessException.of(
                    ErrorCode.NO_LOCAL_PASSWORD,
                    "Tài khoản định danh qua SSO, vui lòng đổi mật khẩu tại nhà cung cấp định danh doanh nghiệp");
        }
        if (!security.matches(request.currentPassword(), user.getPasswordHash())) {
            throw BusinessException.of(
                    ErrorCode.CURRENT_PASSWORD_MISMATCH, "Mật khẩu hiện tại không chính xác");
        }
        if (!Objects.equals(request.newPassword(), request.confirmPassword())) {
            throw BusinessException.of(
                    ErrorCode.PASSWORD_CONFIRMATION_MISMATCH,
                    "Mật khẩu xác nhận không trùng khớp với mật khẩu mới");
        }
        validatePasswordPolicy(request.newPassword());

        List<String> recent = history.findRecentHashes(userId, PageRequest.of(0, HISTORY_WINDOW_LIMIT));
        boolean matchesCurrent = security.matches(request.newPassword(), user.getPasswordHash());
        boolean matchesRecent = recent.stream().anyMatch(h -> security.matches(request.newPassword(), h));
        if (matchesCurrent || matchesRecent) {
            throw BusinessException.of(
                    ErrorCode.PASSWORD_HISTORY_VIOLATION,
                    "Không được sử dụng lại mật khẩu hiện tại hoặc 3 mật khẩu gần nhất");
        }

        history.save(PasswordHistoryEntity.create(userId, user.getPasswordHash(), clock.now()));
        user.changePasswordHash(security.hashPassword(request.newPassword()));
        users.save(user);

        trimHistory(userId);
        security.invalidateAllSessions(userId);
        audit.userPasswordChanged(userId, ip, userAgent);

        return UserMapper.toPasswordChangeResponse(userId, clock.now());
    }

    // ============================================================
    // 8. ADMIN RESET PASSWORD
    // ============================================================

    public PasswordResetResponse adminReset(
            UUID targetUserId, AdminResetUserPasswordRequest request, String ip, String userAgent) {

        ActorPrincipal actor = actorContext.requireCurrentActor();
        UUID adminId = actor.id();

        validateAdminResetPrivilege(actor.roles());
        if (adminId.equals(targetUserId)) {
            throw BusinessException.of(
                    ErrorCode.USE_CHANGE_PASSWORD_INSTEAD,
                    "Không được sử dụng chức năng Quản trị để thiết lập lại mật khẩu của chính mình.");
        }

        UserEntity target = loadOrThrow(targetUserId);
        if (target.isDisabled()) {
            throw BusinessException.of(ErrorCode.USER_NOT_FOUND, "Tài khoản đã bị vô hiệu hóa");
        }

        validateHighRiskResetConfirmation(
                request.reason(),
                Boolean.TRUE.equals(request.confirmRisk()),
                request.targetEmailConfirmation(),
                target.getEmail());

        String tempPassword = security.generateTemporaryPassword();

        if (target.hasLocalPassword()) {
            history.save(
                    PasswordHistoryEntity.create(targetUserId, target.getPasswordHash(), clock.now()));
        }

        target.forcePasswordReset(
                security.hashPassword(tempPassword), Boolean.TRUE.equals(request.forceChangeOnNextLogin()));
        users.save(target);

        trimHistory(targetUserId);
        security.invalidateAllSessions(targetUserId);
        audit.userPasswordReset(adminId, targetUserId, request.reason(), ip, userAgent);

        return UserMapper.toPasswordResetResponse(
                targetUserId, tempPassword, clock.now(), target.isMustChangePassword());
    }

    // ============================================================
    // INTERNAL — validation (inlined từ policies cũ)
    // ============================================================

    private void validateRoleReplacement(
            UUID actorId, UUID targetUserId, Set<String> before, Set<String> after) {
        if (after.isEmpty()) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "Phải có ít nhất 1 vai trò");
        }
        boolean removedAdmin = before.contains(PLATFORM_ADMIN) && !after.contains(PLATFORM_ADMIN);
        if (actorId.equals(targetUserId) && removedAdmin) {
            throw BusinessException.of(
                    ErrorCode.CANNOT_REVOKE_OWN_ADMIN_ROLE, "CANNOT_REVOKE_OWN_ADMIN_ROLE");
        }
        boolean lastAdmin = before.contains(PLATFORM_ADMIN)
                && roles.countActiveUsersWithRole(PLATFORM_ADMIN) <= 1;
        if (removedAdmin && lastAdmin) {
            throw BusinessException.of(ErrorCode.CANNOT_REMOVE_LAST_ADMIN, "CANNOT_REMOVE_LAST_ADMIN");
        }
    }

    private void validateAdminResetPrivilege(Set<String> actorRoles) {
        if (actorRoles == null || actorRoles.isEmpty()) {
            throw BusinessException.of(
                    ErrorCode.ACCESS_DENIED,
                    "Bạn không có quyền thực hiện thiết lập lại mật khẩu người dùng");
        }
        boolean authorized = actorRoles.stream()
                .anyMatch(
                        r -> PLATFORM_ADMIN.equalsIgnoreCase(r) || RESET_PRIVILEGE_ROLE.equalsIgnoreCase(r));
        if (!authorized) {
            throw BusinessException.of(
                    ErrorCode.ACCESS_DENIED,
                    "Chỉ Platform Admin mới được phép thiết lập lại mật khẩu người dùng");
        }
    }

    private void validateHighRiskResetConfirmation(
            String reason, boolean confirmRisk, String confirmationEmail, String actualTargetEmail) {
        if (reason == null || reason.trim().length() < RESET_REASON_MIN_LENGTH) {
            throw BusinessException.of(
                    ErrorCode.CONFIRMATION_REQUIRED,
                    "Lý do thiết lập lại mật khẩu là bắt buộc và phải có độ dài tối thiểu 10 ký tự");
        }
        if (!confirmRisk) {
            throw BusinessException.of(
                    ErrorCode.CONFIRMATION_REQUIRED, "Bắt buộc đánh dấu xác nhận hiểu rõ hậu quả vận hành");
        }
        if (confirmationEmail == null || confirmationEmail.isBlank()) {
            throw BusinessException.of(
                    ErrorCode.CONFIRMATION_REQUIRED,
                    "Bắt buộc nhập lại chính xác địa chỉ Email của tài khoản mục tiêu");
        }
        String expected = actualTargetEmail == null ? "" : actualTargetEmail.trim().toLowerCase(Locale.ROOT);
        String actual = confirmationEmail.trim().toLowerCase(Locale.ROOT);
        if (!actual.equals(expected)) {
            throw BusinessException.of(
                    ErrorCode.CONFIRMATION_REQUIRED,
                    "Địa chỉ Email đối soát không trùng khớp với tài khoản mục tiêu");
        }
    }

    private void validatePasswordPolicy(String password) {
        if (password == null || password.isBlank()) {
            throw BusinessException.of(
                    ErrorCode.PASSWORD_POLICY_VIOLATION, "Mật khẩu không được để trống");
        }
        if (password.length() < PASSWORD_MIN_LENGTH) {
            throw BusinessException.of(
                    ErrorCode.PASSWORD_POLICY_VIOLATION, "Mật khẩu phải có độ dài tối thiểu 8 ký tự");
        }
        if (!HAS_UPPERCASE.matcher(password).matches()) {
            throw BusinessException.of(
                    ErrorCode.PASSWORD_POLICY_VIOLATION, "Mật khẩu phải chứa ít nhất 01 chữ cái viết hoa");
        }
        if (!HAS_DIGIT.matcher(password).matches()) {
            throw BusinessException.of(
                    ErrorCode.PASSWORD_POLICY_VIOLATION, "Mật khẩu phải chứa ít nhất 01 chữ số");
        }
        if (!HAS_SPECIAL.matcher(password).matches()) {
            throw BusinessException.of(
                    ErrorCode.PASSWORD_POLICY_VIOLATION, "Mật khẩu phải chứa ít nhất 01 ký tự đặc biệt");
        }
    }

    // ============================================================
    // INTERNAL — helpers
    // ============================================================

    private UUID requireCurrentUserId() {
        ActorPrincipal actor = actorContext.requireCurrentActor();
        if (!actor.isUser()) {
            throw BusinessException.of(
                    ErrorCode.UNAUTHENTICATED, "Chỉ tài khoản người dùng mới truy cập được");
        }
        return actor.id();
    }

    private UserEntity loadOrThrow(UUID userId) {
        return users
                .findById(userId)
                .orElseThrow(
                        () -> BusinessException.of(ErrorCode.USER_NOT_FOUND, "Không tìm thấy người dùng"));
    }

    private void trimHistory(UUID userId) {
        List<UUID> allIds = history.findIdsDesc(userId);
        if (allIds.size() > HISTORY_WINDOW_LIMIT) {
            history.deleteByUserIdAndIdNotIn(userId, allIds.subList(0, HISTORY_WINDOW_LIMIT));
        }
    }
}