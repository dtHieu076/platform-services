package com.workflowplatform.core.identityaccess.organization.service.impl;

import com.workflowplatform.core.identityaccess.organization.dto.OrganizationDtos.InvitationResponse;
import com.workflowplatform.core.identityaccess.organization.dto.OrganizationDtos.InviteMemberRequest;
import com.workflowplatform.core.identityaccess.organization.dto.SignupDtos.AcceptInvitationRequest;
import com.workflowplatform.core.identityaccess.organization.dto.SignupDtos.AcceptInvitationResponse;
import com.workflowplatform.core.identityaccess.organization.dto.SignupDtos.InvitationPreviewResponse;
import com.workflowplatform.core.identityaccess.organization.entity.OrganizationEntity;
import com.workflowplatform.core.identityaccess.organization.entity.OrganizationInvitationEntity;
import com.workflowplatform.core.identityaccess.organization.entity.OrganizationMemberEntity;
import com.workflowplatform.core.identityaccess.organization.integration.OrganizationPorts.OrganizationAuditPort;
import com.workflowplatform.core.identityaccess.organization.integration.OrganizationPorts.OrganizationEmailPort;
import com.workflowplatform.core.identityaccess.organization.integration.OrganizationPorts.OrganizationUserWriterPort;
import com.workflowplatform.core.identityaccess.organization.integration.OrganizationPorts.OrganizationUserWriterPort.UserSnapshot;
import com.workflowplatform.core.identityaccess.organization.mapper.OrganizationMapper;
import com.workflowplatform.core.identityaccess.organization.policy.OrganizationPolicies.InvitationPolicy;
import com.workflowplatform.core.identityaccess.organization.repository.OrganizationInvitationRepository;
import com.workflowplatform.core.identityaccess.organization.repository.OrganizationMemberRepository;
import com.workflowplatform.core.identityaccess.organization.repository.OrganizationRepository;
import com.workflowplatform.core.identityaccess.organization.security.OrganizationAccessGuard;
import com.workflowplatform.core.identityaccess.organization.service.OrganizationInvitationService;
import com.workflowplatform.core.identityaccess.user.policy.UserPasswordPolicy;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.port.ClockPort;
import com.workflowplatform.core.shared.port.RateLimitPort;
import com.workflowplatform.core.shared.result.RateLimitDecision;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class OrganizationInvitationServiceImpl implements OrganizationInvitationService {
  private static final Duration INVITATION_TTL = Duration.ofDays(7);
  private static final int INVITE_RATE_LIMIT = 30;
  private static final int RESEND_RATE_LIMIT = 5;
  private static final Duration RATE_LIMIT_WINDOW = Duration.ofHours(1);
  private static final int TOKEN_BYTES = 32;
  private final OrganizationRepository organizations;
  private final OrganizationMemberRepository members;
  private final OrganizationInvitationRepository invitations;
  private final OrganizationUserWriterPort userWriter;
  private final OrganizationEmailPort emailPort;
  private final OrganizationAuditPort audit;
  private final OrganizationAccessGuard guard;
  private final InvitationPolicy invitationPolicy;
  private final UserPasswordPolicy passwordPolicy;
  private final RateLimitPort rateLimit;
  private final ClockPort clock;
  private final SecureRandom secureRandom = new SecureRandom();

  @Override
  public InvitationResponse invite(
      UUID actorUserId, UUID organizationId, InviteMemberRequest request) {
    guard.requireOwner(actorUserId, organizationId);
    if (request == null || request.email() == null || request.email().isBlank()) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "INVITATION_EMAIL_REQUIRED");
    }
    String email = request.email().trim().toLowerCase(Locale.ROOT);
    String role =
        request.role() == null || request.role().isBlank()
            ? OrganizationMemberEntity.ROLE_MEMBER
            : request.role();
    Optional<UserSnapshot> existing = userWriter.findByEmail(email);
    if (existing.isPresent()) {
      boolean alreadyMember =
          members
              .findByOrganizationIdAndUserId(organizationId, existing.get().id())
              .map(OrganizationMemberEntity::isActive)
              .orElse(false);
      invitationPolicy.validateNotAlreadyMember(alreadyMember);
    }
    RateLimitDecision decision =
        rateLimit.evaluate("org-invite:" + organizationId, INVITE_RATE_LIMIT, RATE_LIMIT_WINDOW);
    if (!decision.allowed()) {
      throw BusinessException.of(ErrorCode.TOO_MANY_REQUESTS, "INVITATION_RATE_LIMITED");
    }
    Instant now = clock.now();
    invitationPolicy.validateNotPending(invitations.existsPending(organizationId, email, now));
    invitations.revokeExpiredPending(organizationId, email, now);
    OrganizationEntity org =
        organizations
            .findByIdAndDeletedAtIsNull(organizationId)
            .orElseThrow(
                () -> BusinessException.of(ErrorCode.VALIDATION_ERROR, "ORGANIZATION_NOT_FOUND"));
    String inviterName = resolveActorDisplayName(actorUserId);
    String rawToken = newRawToken();
    OrganizationInvitationEntity entity =
        OrganizationInvitationEntity.create(
            organizationId,
            email,
            role,
            sha256(rawToken),
            actorUserId,
            now.plus(INVITATION_TTL),
            now);
    OrganizationInvitationEntity saved = invitations.save(entity);
    emailPort.sendInvitationEmail(email, org.getName(), inviterName, saved.getRole(), rawToken);
    audit.recordMemberInvited(actorUserId, organizationId, email, saved.getRole());
    return OrganizationMapper.toInvitationResponse(saved, now);
  }

  @Override
  @Transactional(readOnly = true)
  public List<InvitationResponse> listPending(UUID actorUserId, UUID organizationId) {
    guard.requireOwner(actorUserId, organizationId);
    Instant now = clock.now();
    return invitations.findPendingByOrganization(organizationId).stream()
        .map(inv -> OrganizationMapper.toInvitationResponse(inv, now))
        .toList();
  }

  @Override
  public void resend(UUID actorUserId, UUID organizationId, UUID invitationId) {
    guard.requireOwner(actorUserId, organizationId);
    OrganizationInvitationEntity invitation = loadPendingOrThrow(organizationId, invitationId);
    RateLimitDecision decision =
        rateLimit.evaluate(
            "org-invite-resend:" + invitationId, RESEND_RATE_LIMIT, RATE_LIMIT_WINDOW);
    if (!decision.allowed()) {
      throw BusinessException.of(ErrorCode.TOO_MANY_REQUESTS, "INVITATION_RESEND_RATE_LIMITED");
    }
    OrganizationEntity org =
        organizations
            .findByIdAndDeletedAtIsNull(organizationId)
            .orElseThrow(
                () -> BusinessException.of(ErrorCode.VALIDATION_ERROR, "ORGANIZATION_NOT_FOUND"));
    Instant now = clock.now();
    String rawToken = newRawToken();
    OrganizationInvitationEntity refreshed =
        OrganizationInvitationEntity.create(
            organizationId,
            invitation.getEmail(),
            invitation.getRole(),
            sha256(rawToken),
            actorUserId,
            now.plus(INVITATION_TTL),
            now);
    invitation.revoke(now);
    invitations.saveAndFlush(invitation);
    invitations.save(refreshed);
    emailPort.sendInvitationEmail(
        invitation.getEmail(),
        org.getName(),
        resolveActorDisplayName(actorUserId),
        refreshed.getRole(),
        rawToken);
  }

  @Override
  public void revoke(UUID actorUserId, UUID organizationId, UUID invitationId) {
    guard.requireOwner(actorUserId, organizationId);
    OrganizationInvitationEntity invitation = loadPendingOrThrow(organizationId, invitationId);
    invitation.revoke(clock.now());
    invitations.save(invitation);
  }

  @Override
  @Transactional(readOnly = true)
  public InvitationPreviewResponse preview(String rawToken) {
    if (rawToken == null || rawToken.isBlank()) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "INVITATION_TOKEN_REQUIRED");
    }
    Instant now = clock.now();
    OrganizationInvitationEntity invitation =
        invitations
            .findByTokenHash(sha256(rawToken.trim()))
            .orElseThrow(
                () -> BusinessException.of(ErrorCode.VALIDATION_ERROR, "INVITATION_TOKEN_INVALID"));
    invitation.assertUsable(now);

    OrganizationEntity org =
        organizations
            .findByIdAndDeletedAtIsNull(invitation.getOrganizationId())
            .orElseThrow(
                () -> BusinessException.of(ErrorCode.VALIDATION_ERROR, "ORGANIZATION_NOT_FOUND"));

    Optional<UserSnapshot> userOpt = userWriter.findByEmail(invitation.getEmail());
    boolean accountExists = userOpt.isPresent();
    boolean hasLocalPassword = userOpt.map(UserSnapshot::hasLocalPassword).orElse(false);

    return new InvitationPreviewResponse(
        org.getId(),
        org.getName(),
        invitation.getEmail(),
        invitation.getRole(),
        resolveActorDisplayName(invitation.getInvitedBy()),
        invitation.getExpiresAt(),
        accountExists,
        hasLocalPassword);
  }

  @Override
  public AcceptInvitationResponse acceptForVerifiedEmail(
      String rawToken, String verifiedEmail, String displayName) {
    if (rawToken == null || rawToken.isBlank()) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "INVITATION_TOKEN_REQUIRED");
    }
    if (verifiedEmail == null || verifiedEmail.isBlank()) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "EMAIL_REQUIRED");
    }
    Instant now = clock.now();
    OrganizationInvitationEntity invitation =
        invitations
            .findByTokenHash(sha256(rawToken.trim()))
            .orElseThrow(
                () -> BusinessException.of(ErrorCode.VALIDATION_ERROR, "INVITATION_TOKEN_INVALID"));

    String normalizedVerified = verifiedEmail.trim().toLowerCase(Locale.ROOT);
    if (!invitation.getEmail().equalsIgnoreCase(normalizedVerified)) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "INVITATION_EMAIL_MISMATCH");
    }
    invitation.accept(now);

    Optional<UserSnapshot> existing = userWriter.findByEmail(invitation.getEmail());
    boolean accountCreated = false;
    UUID userId;

    if (existing.isPresent()) {
      UserSnapshot user = existing.get();
      if (user.isDisabled()) {
        throw BusinessException.of(ErrorCode.ACCESS_DENIED, "ACCOUNT_DISABLED");
      }
      userId = user.id();
      if (!user.isVerified()) {
        userWriter.markEmailVerified(userId);
      }
    } else {
      userId = userWriter.createSsoUser(invitation.getEmail(), displayName);
      accountCreated = true;
    }

    OrganizationMemberEntity membership = activateMembership(invitation, userId, now);
    invitations.save(invitation);
    userWriter.setDefaultOrganization(userId, invitation.getOrganizationId());
    audit.recordMemberJoined(userId, invitation.getOrganizationId(), membership.getRole());

    return new AcceptInvitationResponse(
        userId,
        invitation.getEmail(),
        invitation.getOrganizationId(),
        membership.getId(),
        accountCreated);
  }

  @Override
  public AcceptInvitationResponse accept(AcceptInvitationRequest request) {
    if (request == null || request.token() == null || request.token().isBlank()) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "INVITATION_TOKEN_REQUIRED");
    }
    Instant now = clock.now();
    OrganizationInvitationEntity invitation =
        invitations
            .findByTokenHash(sha256(request.token().trim()))
            .orElseThrow(
                () -> BusinessException.of(ErrorCode.VALIDATION_ERROR, "INVITATION_TOKEN_INVALID"));
    invitation.accept(now);
    Optional<UserSnapshot> existing = userWriter.findByEmail(invitation.getEmail());
    boolean accountCreated = false;
    UUID userId;
    if (existing.isPresent()) {
      UserSnapshot user = existing.get();
      if (user.isDisabled()) {
        throw BusinessException.of(ErrorCode.ACCESS_DENIED, "ACCOUNT_DISABLED");
      }
      userId = user.id();
      if (!user.isVerified()) userWriter.markEmailVerified(userId);
    } else {
      if (request.password() == null || request.password().isBlank()) {
        throw BusinessException.of(ErrorCode.PASSWORD_REQUIRED);
      }
      String displayName =
          request.displayName() == null || request.displayName().isBlank()
              ? invitation.getEmail()
              : request.displayName();
      passwordPolicy.validatePasswordPolicy(request.password());
      userId = userWriter.createPendingUser(invitation.getEmail(), displayName, request.password());
      userWriter.markEmailVerified(userId);
      accountCreated = true;
    }
    OrganizationMemberEntity membership = activateMembership(invitation, userId, now);
    invitations.save(invitation);
    userWriter.setDefaultOrganization(userId, invitation.getOrganizationId());
    audit.recordMemberJoined(userId, invitation.getOrganizationId(), membership.getRole());
    return new AcceptInvitationResponse(
        userId,
        invitation.getEmail(),
        invitation.getOrganizationId(),
        membership.getId(),
        accountCreated);
  }

  private OrganizationMemberEntity activateMembership(
      OrganizationInvitationEntity invitation, UUID userId, Instant now) {
    OrganizationMemberEntity membership =
        members
            .findByOrganizationIdAndUserId(invitation.getOrganizationId(), userId)
            .map(existingMember -> {
              if (!existingMember.isActive()) {
                existingMember.rejoin(invitation.getRole(), now);
              }
              return existingMember;
            })
            .orElseGet(() ->
                OrganizationMemberEntity.createActive(
                    invitation.getOrganizationId(), userId, invitation.getRole(), now));
    return members.save(membership);
  }

  private OrganizationInvitationEntity loadPendingOrThrow(UUID organizationId, UUID invitationId) {
    return invitations
        .findById(invitationId)
        .filter(i -> i.getOrganizationId().equals(organizationId))
        .filter(i -> i.getAcceptedAt() == null && i.getRevokedAt() == null)
        .orElseThrow(
            () -> BusinessException.of(ErrorCode.VALIDATION_ERROR, "INVITATION_NOT_FOUND"));
  }

  private String newRawToken() {
    byte[] bytes = new byte[TOKEN_BYTES];
    secureRandom.nextBytes(bytes);
    return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
  }

  private String resolveActorDisplayName(UUID actorUserId) {
    return userWriter
        .findById(actorUserId)
        .map(u ->
            (u.displayName() != null && !u.displayName().isBlank()) ? u.displayName() : u.email())
        .orElse("Workspace Owner");
  }

  private static String sha256(String input) {
    try {
      byte[] digest =
          MessageDigest.getInstance("SHA-256").digest(input.getBytes(StandardCharsets.UTF_8));
      return HexFormat.of().formatHex(digest);
    } catch (Exception e) {
      throw new IllegalStateException("TOKEN_HASH_FAILED", e);
    }
  }
}
