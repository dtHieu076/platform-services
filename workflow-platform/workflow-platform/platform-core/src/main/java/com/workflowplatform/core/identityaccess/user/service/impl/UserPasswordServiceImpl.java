package com.workflowplatform.core.identityaccess.user.service.impl;

import com.workflowplatform.core.identityaccess.user.dto.request.AdminResetUserPasswordRequest;
import com.workflowplatform.core.identityaccess.user.dto.request.ChangeMyPasswordRequest;
import com.workflowplatform.core.identityaccess.user.dto.response.PasswordChangeResponse;
import com.workflowplatform.core.identityaccess.user.dto.response.PasswordResetResponse;
import com.workflowplatform.core.identityaccess.user.entity.PasswordHistoryEntity;
import com.workflowplatform.core.identityaccess.user.entity.UserEntity;
import com.workflowplatform.core.identityaccess.user.integration.PasswordHashPort;
import com.workflowplatform.core.identityaccess.user.integration.UserAuditPort;
import com.workflowplatform.core.identityaccess.user.integration.UserSessionPort;
import com.workflowplatform.core.identityaccess.user.mapper.UserMapper;
import com.workflowplatform.core.identityaccess.user.policy.AdminPasswordResetPolicy;
import com.workflowplatform.core.identityaccess.user.policy.UserPasswordPolicy;
import com.workflowplatform.core.identityaccess.user.repository.PasswordHistoryRepository;
import com.workflowplatform.core.identityaccess.user.repository.UserRepository;
import com.workflowplatform.core.identityaccess.user.service.UserPasswordService;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.port.ClockPort;
import com.workflowplatform.core.shared.security.ActorContextPort;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class UserPasswordServiceImpl implements UserPasswordService {

  private static final int HISTORY_WINDOW_LIMIT = 3;

  private final UserRepository users;
  private final PasswordHistoryRepository history;
  private final PasswordHashPort passwordHash;
  private final UserSessionPort sessions;
  private final UserAuditPort audit;
  private final AdminPasswordResetPolicy resetPolicy;
  private final UserPasswordPolicy passwordPolicy;
  private final ActorContextPort actorContext;
  private final ClockPort clock;

  // ============================================================
  // 1. CHANGE MY PASSWORD
  // ============================================================

  @Override
  public PasswordChangeResponse changeMyPassword(
      UUID userId, ChangeMyPasswordRequest request, String ip, String userAgent) {

    UserEntity user = loadOrThrow(userId);

    passwordPolicy.validateHasLocalPassword(user.hasLocalPassword());
    passwordPolicy.validateCurrentPasswordMatches(
        passwordHash.matches(request.currentPassword(), user.getPasswordHash()));
    passwordPolicy.validateConfirmation(request.newPassword(), request.confirmPassword());
    passwordPolicy.validatePasswordPolicy(request.newPassword());

    List<String> recent = history.findRecentHashes(userId, PageRequest.of(0, HISTORY_WINDOW_LIMIT));
    boolean matchesCurrent = passwordHash.matches(request.newPassword(), user.getPasswordHash());
    boolean matchesRecent =
        recent.stream().anyMatch(h -> passwordHash.matches(request.newPassword(), h));
    passwordPolicy.validateNotReused(matchesCurrent, matchesRecent);

    history.save(PasswordHistoryEntity.create(userId, user.getPasswordHash(), clock.now()));

    user.changePasswordHash(passwordHash.hash(request.newPassword()));
    users.save(user);

    trimHistory(userId);
    sessions.invalidateAllSessions(userId);
    audit.userPasswordChanged(userId, ip, userAgent);

    return UserMapper.toPasswordChangeResponse(userId, clock.now());
  }

  // ============================================================
  // 2. ADMIN RESET
  // ============================================================

  @Override
  public PasswordResetResponse adminReset(
      UUID adminId,
      UUID targetUserId,
      AdminResetUserPasswordRequest request,
      String ip,
      String userAgent) {

    resetPolicy.validateAdminPrivilege(actorContext.requireCurrentActor().roles());
    resetPolicy.validateNotSelfReset(adminId, targetUserId);

    UserEntity target = loadOrThrow(targetUserId);
    if (target.isDisabled()) {
      throw BusinessException.of(ErrorCode.USER_NOT_FOUND, "Tài khoản đã bị vô hiệu hóa");
    }

    resetPolicy.validateHighRiskConfirmation(
        request.reason(),
        Boolean.TRUE.equals(request.confirmRisk()),
        request.targetEmailConfirmation(),
        target.getEmail());

    String tempPassword = passwordHash.generateTemporaryPassword();

    if (target.hasLocalPassword()) {
      history.save(
          PasswordHistoryEntity.create(targetUserId, target.getPasswordHash(), clock.now()));
    }

    target.forcePasswordReset(
        passwordHash.hash(tempPassword), Boolean.TRUE.equals(request.forceChangeOnNextLogin()));
    users.save(target);

    trimHistory(targetUserId);
    sessions.invalidateAllSessions(targetUserId);
    audit.userPasswordReset(adminId, targetUserId, request.reason(), ip, userAgent);

    return UserMapper.toPasswordResetResponse(
        targetUserId, tempPassword, clock.now(), target.isMustChangePassword());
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

  private void trimHistory(UUID userId) {
    List<UUID> allIds = history.findIdsDesc(userId);
    if (allIds.size() > HISTORY_WINDOW_LIMIT) {
      history.deleteByUserIdAndIdNotIn(userId, allIds.subList(0, HISTORY_WINDOW_LIMIT));
    }
  }
}
