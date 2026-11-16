package com.workflowplatform.core.identityaccess.organization.service.impl;

import com.workflowplatform.core.identityaccess.authentication.repository.RefreshTokenSessionRepository;
import com.workflowplatform.core.identityaccess.organization.dto.OrganizationDtos.CreateOrganizationRequest;
import com.workflowplatform.core.identityaccess.organization.dto.OrganizationDtos.OrganizationResponse;
import com.workflowplatform.core.identityaccess.organization.dto.OrganizationDtos.UpdateOrganizationRequest;
import com.workflowplatform.core.identityaccess.organization.entity.OrganizationEntity;
import com.workflowplatform.core.identityaccess.organization.entity.OrganizationMemberEntity;
import com.workflowplatform.core.identityaccess.organization.integration.OrganizationPorts.OrganizationAuditPort;
import com.workflowplatform.core.identityaccess.organization.integration.OrganizationPorts.OrganizationUserWriterPort;
import com.workflowplatform.core.identityaccess.organization.mapper.OrganizationMapper;
import com.workflowplatform.core.identityaccess.organization.policy.OrganizationPolicies.CreationPolicy;
import com.workflowplatform.core.identityaccess.organization.policy.OrganizationPolicies.SlugPolicy;
import com.workflowplatform.core.identityaccess.organization.repository.OrganizationMemberRepository;
import com.workflowplatform.core.identityaccess.organization.repository.OrganizationRepository;
import com.workflowplatform.core.identityaccess.organization.security.OrganizationAccessGuard;
import com.workflowplatform.core.identityaccess.organization.service.OrganizationCommandService;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.port.ClockPort;
import com.workflowplatform.core.systemconfig.entity.EnvironmentEntity;
import com.workflowplatform.core.systemconfig.repository.EnvironmentRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class OrganizationCommandServiceImpl implements OrganizationCommandService {
  private final OrganizationRepository organizations;
  private final OrganizationMemberRepository members;
  private final EnvironmentRepository environments;
  private final RefreshTokenSessionRepository refreshTokens;
  private final OrganizationUserWriterPort userWriter;
  private final OrganizationAccessGuard guard;
  private final CreationPolicy creationPolicy;
  private final SlugPolicy slugPolicy;
  private final OrganizationAuditPort audit;
  private final ClockPort clock;

  @Override
  public OrganizationResponse create(UUID actorUserId, CreateOrganizationRequest request) {
    if (request == null || request.name() == null || request.name().isBlank()) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "ORGANIZATION_NAME_REQUIRED");
    }
    String slug =
        request.slug() == null || request.slug().isBlank()
            ? slugPolicy.slugify(request.name())
            : request.slug().trim().toLowerCase(java.util.Locale.ROOT);
    creationPolicy.validateUniqueSlug(organizations.existsBySlugIgnoreCaseAndDeletedAtIsNull(slug));
    Instant now = clock.now();
    OrganizationEntity org =
        OrganizationEntity.create(request.name(), slug, actorUserId, OrganizationEntity.PLAN_FREE);
    org = organizations.save(org);
    OrganizationMemberEntity owner =
        OrganizationMemberEntity.createActive(
            org.getId(), actorUserId, OrganizationMemberEntity.ROLE_OWNER, now);
    members.save(owner);
    String defaultEnvKey = org.getSlug() + "-" + org.getId().toString().substring(0, 8);
    EnvironmentEntity defaultEnv =
        EnvironmentEntity.create(
            defaultEnvKey, "Default", "Auto-provisioned environment for workspace", false);
    defaultEnv.setOrganizationId(org.getId());
    defaultEnv.setDefault(true);
    environments.save(defaultEnv);
    audit.recordOrganizationCreated(actorUserId, org.getId(), org.getSlug());
    return OrganizationMapper.toResponse(org);
  }

  @Override
  public OrganizationResponse update(
      UUID actorUserId, UUID organizationId, UpdateOrganizationRequest request) {
    guard.requireOwner(actorUserId, organizationId);
    if (request == null) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "REQUEST_REQUIRED");
    }
    OrganizationEntity org =
        organizations
            .findByIdAndDeletedAtIsNull(organizationId)
            .orElseThrow(
                () -> BusinessException.of(ErrorCode.VALIDATION_ERROR, "ORGANIZATION_NOT_FOUND"));
    if (request.slug() != null && !request.slug().isBlank()) {
      String nextSlug = request.slug().trim().toLowerCase(java.util.Locale.ROOT);
      if (!nextSlug.equalsIgnoreCase(org.getSlug())) {
        creationPolicy.validateUniqueSlug(
            organizations.existsBySlugIgnoreCaseAndDeletedAtIsNull(nextSlug));
      }
    }
    org.rename(request.name(), request.slug());
    OrganizationEntity saved = organizations.save(org);
    audit.recordOrganizationUpdated(actorUserId, saved.getId(), saved.getSlug());
    return OrganizationMapper.toResponse(saved);
  }

  @Override
  public void delete(UUID actorUserId, UUID organizationId) {
    guard.requireOwner(actorUserId, organizationId);
    OrganizationEntity org =
        organizations
            .findByIdAndDeletedAtIsNull(organizationId)
            .orElseThrow(
                () -> BusinessException.of(ErrorCode.VALIDATION_ERROR, "ORGANIZATION_NOT_FOUND"));
    Instant now = clock.now();
    List<UUID> memberUserIds =
        members
            .findByOrganizationIdAndStatus(organizationId, OrganizationMemberEntity.STATUS_ACTIVE)
            .stream()
            .map(OrganizationMemberEntity::getUserId)
            .toList();
    org.softDelete(now);
    organizations.save(org);
    refreshTokens.revokeAllByOrganizationId(org.getId(), now, "ORGANIZATION_DELETED");
    userWriter.reassignDefaultOrganizationOnDelete(org.getId(), memberUserIds);
    audit.recordOrganizationDeleted(actorUserId, org.getId(), org.getSlug());
  }

  @Override
  public void setDefault(UUID actorUserId, UUID organizationId) {
    guard.requireActiveMember(actorUserId, organizationId);
    organizations
        .findByIdAndDeletedAtIsNull(organizationId)
        .orElseThrow(
            () -> BusinessException.of(ErrorCode.VALIDATION_ERROR, "ORGANIZATION_NOT_FOUND"));
    userWriter.setDefaultOrganization(actorUserId, organizationId);
  }
}
