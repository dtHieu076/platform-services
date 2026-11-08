package com.workflowplatform.core.identityaccess.organization.service.impl;

import com.workflowplatform.core.identityaccess.organization.entity.OrganizationMemberEntity;
import com.workflowplatform.core.identityaccess.organization.integration.OrganizationPorts.OrganizationAuditPort;
import com.workflowplatform.core.identityaccess.organization.policy.OrganizationPolicies.MemberRolePolicy;
import com.workflowplatform.core.identityaccess.organization.repository.OrganizationMemberRepository;
import com.workflowplatform.core.identityaccess.organization.security.OrganizationAccessGuard;
import com.workflowplatform.core.identityaccess.organization.service.OrganizationMemberCommandService;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import java.util.Locale;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class OrganizationMemberCommandServiceImpl implements OrganizationMemberCommandService {

  private final OrganizationMemberRepository members;
  private final OrganizationAccessGuard guard;
  private final MemberRolePolicy rolePolicy;
  private final OrganizationAuditPort audit;

  @Override
  public void changeRole(
      UUID actorUserId, UUID organizationId, UUID targetUserId, String role) {
    guard.requireOwner(actorUserId, organizationId);
    if (actorUserId.equals(targetUserId)) {
      throw BusinessException.of(
          ErrorCode.VALIDATION_ERROR, "ORGANIZATION_CANNOT_CHANGE_OWN_ROLE");
    }
    OrganizationMemberEntity target = loadActiveMember(organizationId, targetUserId);
    String normalized = normalizeRole(role);
    if (normalized.equalsIgnoreCase(target.getRole())) return;

    if (target.isOwner()
        && OrganizationMemberEntity.ROLE_MEMBER.equalsIgnoreCase(normalized)) {
      rolePolicy.validateOwnerChange(members.countOtherActiveOwners(organizationId, targetUserId));
    }

    String oldRole = target.getRole();
    target.changeRole(normalized);
    members.save(target);

    if (OrganizationMemberEntity.ROLE_OWNER.equalsIgnoreCase(normalized)) {
      guard.requireOwner(actorUserId, organizationId);
    }
    audit.recordMemberRoleChanged(actorUserId, organizationId, targetUserId, oldRole, normalized);
  }

  @Override
  public void remove(UUID actorUserId, UUID organizationId, UUID targetUserId) {
    guard.requireOwner(actorUserId, organizationId);
    if (actorUserId.equals(targetUserId)) {
      rolePolicy.validateSelfRemoval(true);
    }
    OrganizationMemberEntity target = loadActiveMember(organizationId, targetUserId);
    if (target.isOwner()) {
      rolePolicy.validateOwnerChange(members.countOtherActiveOwners(organizationId, targetUserId));
    }
    target.remove();
    members.save(target);
    audit.recordMemberRemoved(actorUserId, organizationId, targetUserId);
  }

  private OrganizationMemberEntity loadActiveMember(UUID organizationId, UUID userId) {
    return members
        .findByOrganizationIdAndUserId(organizationId, userId)
        .filter(OrganizationMemberEntity::isActive)
        .orElseThrow(
            () ->
                BusinessException.of(
                    ErrorCode.VALIDATION_ERROR, "ORGANIZATION_MEMBER_NOT_FOUND"));
  }

  private static String normalizeRole(String value) {
    if (value == null || value.isBlank()) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "MEMBER_ROLE_REQUIRED");
    }
    String normalized = value.trim().toLowerCase(Locale.ROOT);
    if (!normalized.equals(OrganizationMemberEntity.ROLE_OWNER)
        && !normalized.equals(OrganizationMemberEntity.ROLE_MEMBER)) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "MEMBER_ROLE_INVALID");
    }
    return normalized;
  }
}