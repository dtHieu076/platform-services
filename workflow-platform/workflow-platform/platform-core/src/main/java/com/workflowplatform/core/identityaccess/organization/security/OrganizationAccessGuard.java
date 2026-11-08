package com.workflowplatform.core.identityaccess.organization.security;

import com.workflowplatform.core.identityaccess.organization.entity.OrganizationMemberEntity;
import com.workflowplatform.core.identityaccess.organization.repository.OrganizationMemberRepository;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class OrganizationAccessGuard {

  private final OrganizationMemberRepository members;

  public OrganizationMemberEntity requireActiveMember(UUID userId, UUID organizationId) {
    return members
        .findByOrganizationIdAndUserId(organizationId, userId)
        .filter(OrganizationMemberEntity::isActive)
        .orElseThrow(
            () ->
                BusinessException.of(
                    ErrorCode.ACCESS_DENIED, "ORGANIZATION_ACCESS_DENIED"));
  }

  public OrganizationMemberEntity requireOwner(UUID userId, UUID organizationId) {
    OrganizationMemberEntity m = requireActiveMember(userId, organizationId);
    if (!m.isOwner()) {
      throw BusinessException.of(
          ErrorCode.ACCESS_DENIED, "ORGANIZATION_OWNER_REQUIRED");
    }
    return m;
  }

  public boolean isActiveMember(UUID userId, UUID organizationId) {
    return members
        .findByOrganizationIdAndUserId(organizationId, userId)
        .map(OrganizationMemberEntity::isActive)
        .orElse(false);
  }

  public Optional<OrganizationMemberEntity> findActiveMember(
      UUID userId, UUID organizationId) {
    return members
        .findByOrganizationIdAndUserId(organizationId, userId)
        .filter(OrganizationMemberEntity::isActive);
  }
}