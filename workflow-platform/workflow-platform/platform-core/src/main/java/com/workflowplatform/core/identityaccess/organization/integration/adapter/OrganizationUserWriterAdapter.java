package com.workflowplatform.core.identityaccess.organization.integration.adapter;

import com.workflowplatform.core.identityaccess.organization.entity.OrganizationMemberEntity;
import com.workflowplatform.core.identityaccess.organization.integration.OrganizationPorts.OrganizationUserWriterPort;
import com.workflowplatform.core.identityaccess.organization.repository.OrganizationMemberRepository;
import com.workflowplatform.core.identityaccess.user.entity.UserEntity;
import com.workflowplatform.core.identityaccess.user.integration.port.UserSecurityPort;
import com.workflowplatform.core.identityaccess.user.repository.UserRepository;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.port.ClockPort;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class OrganizationUserWriterAdapter implements OrganizationUserWriterPort {
  private final UserRepository users;
  private final OrganizationMemberRepository members;
  private final UserSecurityPort security;
  private final ClockPort clock;

  @Override
  public UUID createPendingUser(String email, String displayName, String rawPassword) {
    if (rawPassword == null || rawPassword.isBlank()) {
      throw BusinessException.of(ErrorCode.PASSWORD_REQUIRED);
    }
    String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
    if (users.existsByEmail(normalizedEmail)) {
      throw BusinessException.of(ErrorCode.EMAIL_ALREADY_EXISTS, "EMAIL_ALREADY_EXISTS");
    }
    UserEntity user =
        UserEntity.createPending(normalizedEmail, displayName, security.hashPassword(rawPassword));
    return users.save(user).getId();
  }

  @Override
  public UUID createSsoUser(String email, String displayName) {
    String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
    if (users.existsByEmail(normalizedEmail)) {
      throw BusinessException.of(ErrorCode.EMAIL_ALREADY_EXISTS, "EMAIL_ALREADY_EXISTS");
    }
    String safeName =
        (displayName == null || displayName.trim().length() < 2)
            ? normalizedEmail
            : displayName.trim();
    UserEntity user = UserEntity.createSsoUser(normalizedEmail, safeName);
    user.verifyEmail(clock.now());
    return users.save(user).getId();
  }

  @Override
  public void markEmailVerified(UUID userId) {
    users
        .findById(userId)
        .ifPresent(u -> {
          u.verifyEmail(clock.now());
          users.save(u);
        });
  }

  @Override
  public void setDefaultOrganization(UUID userId, UUID organizationId) {
    users
        .findById(userId)
        .ifPresent(u -> {
          u.setDefaultOrganizationId(organizationId);
          users.save(u);
        });
  }

  @Override
  public Optional<UUID> findDefaultOrganizationId(UUID userId) {
    if (userId == null) {
      return Optional.empty();
    }
    return users.findById(userId).map(UserEntity::getDefaultOrganizationId);
  }

  @Override
  public void reassignDefaultOrganizationOnDelete(
      UUID deletedOrganizationId, java.util.List<UUID> affectedUserIds) {
    if (deletedOrganizationId == null || affectedUserIds == null || affectedUserIds.isEmpty()) {
      return;
    }
    for (UUID userId : affectedUserIds) {
      users
          .findById(userId)
          .filter(u -> deletedOrganizationId.equals(u.getDefaultOrganizationId()))
          .ifPresent(u -> {
            UUID fallbackOrgId =
                members
                    .findByUserIdAndStatus(userId, OrganizationMemberEntity.STATUS_ACTIVE)
                    .stream()
                    .map(OrganizationMemberEntity::getOrganizationId)
                    .filter(id -> !deletedOrganizationId.equals(id))
                    .findFirst()
                    .orElse(null);
            u.setDefaultOrganizationId(fallbackOrgId);
            users.save(u);
          });
    }
  }

  @Override
  public Optional<UserSnapshot> findByEmail(String email) {
    if (email == null || email.isBlank()) return Optional.empty();
    return users
        .findByEmail(email.trim().toLowerCase(Locale.ROOT))
        .map(u ->
            new UserSnapshot(
                u.getId(),
                u.getEmail(),
                u.getDisplayName(),
                u.getStatus(),
                u.getDeletedAt(),
                u.getEmailVerifiedAt(),
                u.hasLocalPassword()));
  }

  @Override
  public boolean existsByEmail(String email) {
    if (email == null || email.isBlank()) return false;
    return users.existsByEmail(email.trim().toLowerCase(Locale.ROOT));
  }

  @Override
  public Optional<UserSnapshot> findById(UUID userId) {
    if (userId == null) return Optional.empty();
    return users
        .findById(userId)
        .map(u ->
            new UserSnapshot(
                u.getId(),
                u.getEmail(),
                u.getDisplayName(),
                u.getStatus(),
                u.getDeletedAt(),
                u.getEmailVerifiedAt(),
                u.hasLocalPassword()));
  }
}
