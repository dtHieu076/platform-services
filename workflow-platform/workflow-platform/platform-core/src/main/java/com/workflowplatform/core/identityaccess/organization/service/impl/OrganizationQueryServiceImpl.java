package com.workflowplatform.core.identityaccess.organization.service.impl;

import com.workflowplatform.core.identityaccess.lookup.LookupContracts.IdentityResponse;
import com.workflowplatform.core.identityaccess.lookup.LookupService;
import com.workflowplatform.core.identityaccess.organization.dto.OrganizationDtos.OrganizationDetailResponse;
import com.workflowplatform.core.identityaccess.organization.dto.OrganizationDtos.OrganizationMemberResponse;
import com.workflowplatform.core.identityaccess.organization.dto.OrganizationDtos.OrganizationResponse;
import com.workflowplatform.core.identityaccess.organization.dto.OrganizationDtos.OrganizationSummaryResponse;
import com.workflowplatform.core.identityaccess.organization.entity.OrganizationEntity;
import com.workflowplatform.core.identityaccess.organization.entity.OrganizationMemberEntity;
import com.workflowplatform.core.identityaccess.organization.mapper.OrganizationMapper;
import com.workflowplatform.core.identityaccess.organization.repository.OrganizationInvitationRepository;
import com.workflowplatform.core.identityaccess.organization.repository.OrganizationMemberRepository;
import com.workflowplatform.core.identityaccess.organization.repository.OrganizationRepository;
import com.workflowplatform.core.identityaccess.organization.security.OrganizationAccessGuard;
import com.workflowplatform.core.identityaccess.organization.service.OrganizationQueryService;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrganizationQueryServiceImpl implements OrganizationQueryService {

    private final OrganizationRepository organizations;
    private final OrganizationMemberRepository members;
    private final OrganizationInvitationRepository invitations;
    private final OrganizationAccessGuard guard;
    private final LookupService lookup;

    @Override
    public List<OrganizationSummaryResponse> listForUser(UUID userId) {
        List<OrganizationMemberEntity> memberships = members.findByUserIdAndStatus(userId,
                OrganizationMemberEntity.STATUS_ACTIVE);
        if (memberships.isEmpty())
            return List.of();

        List<UUID> orgIds = memberships.stream().map(OrganizationMemberEntity::getOrganizationId).toList();
        Map<UUID, OrganizationEntity> orgById = organizations.findAllByIdInAndDeletedAtIsNull(orgIds).stream()
                .collect(Collectors.toMap(OrganizationEntity::getId, Function.identity()));

        return memberships.stream()
                .map(
                        m -> {
                            OrganizationEntity org = orgById.get(m.getOrganizationId());
                            if (org == null)
                                return null;
                            boolean isDefault = org.getId().equals(findDefaultOrgFor(userId).orElse(null));
                            return OrganizationMapper.toSummary(org, m, isDefault);
                        })
                .filter(java.util.Objects::nonNull)
                .toList();
    }

    @Override
    public OrganizationDetailResponse detail(UUID actorUserId, UUID organizationId) {
        guard.requireActiveMember(actorUserId, organizationId);
        OrganizationEntity org = organizations
                .findByIdAndDeletedAtIsNull(organizationId)
                .orElseThrow(
                        () -> BusinessException.of(
                                ErrorCode.VALIDATION_ERROR, "ORGANIZATION_NOT_FOUND"));

        List<OrganizationMemberEntity> activeMembers = members.findByOrganizationIdAndStatus(
                organizationId, OrganizationMemberEntity.STATUS_ACTIVE);

        List<OrganizationMemberResponse> memberResponses = activeMembers.stream()
                .map(
                        m -> {
                            Optional<IdentityResponse> identity = lookup.findIdentityById(m.getUserId());
                            String email = identity.map(IdentityResponse::email).orElse(null);
                            String displayName = identity.map(IdentityResponse::displayName).orElse(null);
                            return OrganizationMapper.toMemberResponse(m, email, displayName);
                        })
                .toList();

        int pendingInvitationCount = invitations.findPendingByOrganization(organizationId).size();

        return new OrganizationDetailResponse(
                OrganizationMapper.toResponse(org), memberResponses, pendingInvitationCount);
    }

    @Override
    public List<OrganizationMemberResponse> listMembers(UUID actorUserId, UUID organizationId) {
        guard.requireActiveMember(actorUserId, organizationId);
        return members
                .findByOrganizationIdAndStatus(organizationId, OrganizationMemberEntity.STATUS_ACTIVE)
                .stream()
                .map(
                        m -> {
                            Optional<IdentityResponse> identity = lookup.findIdentityById(m.getUserId());
                            return OrganizationMapper.toMemberResponse(
                                    m,
                                    identity.map(IdentityResponse::email).orElse(null),
                                    identity.map(IdentityResponse::displayName).orElse(null));
                        })
                .toList();
    }

    private Optional<UUID> findDefaultOrgFor(UUID userId) {
        return members.findByUserIdAndStatus(userId, OrganizationMemberEntity.STATUS_ACTIVE).stream()
                .map(OrganizationMemberEntity::getOrganizationId)
                .findFirst();
    }
}