package com.workflowplatform.core.identityaccess.authentication.integration.adapter;

import com.workflowplatform.core.identityaccess.authentication.integration.AuthenticationOrganizationPort;
import com.workflowplatform.core.identityaccess.organization.entity.OrganizationEntity;
import com.workflowplatform.core.identityaccess.organization.entity.OrganizationMemberEntity;
import com.workflowplatform.core.identityaccess.organization.repository.OrganizationMemberRepository;
import com.workflowplatform.core.identityaccess.organization.repository.OrganizationRepository;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AuthenticationOrganizationAdapter implements AuthenticationOrganizationPort {

    private final OrganizationMemberRepository members;
    private final OrganizationRepository organizations;

    @Override
    public Optional<UUID> findFirstActiveOrganizationId(UUID userId) {
        if (userId == null)
            return Optional.empty();
        return members
                .findByUserIdAndStatus(userId, OrganizationMemberEntity.STATUS_ACTIVE)
                .stream()
                .map(OrganizationMemberEntity::getOrganizationId)
                .findFirst();
    }

    @Override
    public boolean isActiveMember(UUID userId, UUID organizationId) {
        if (userId == null || organizationId == null)
            return false;
        return members.existsByOrganizationIdAndUserIdAndStatus(
                organizationId, userId, OrganizationMemberEntity.STATUS_ACTIVE);
    }

    @Override
    public List<OrganizationSummary> listActiveOrganizations(UUID userId) {
        if (userId == null)
            return List.of();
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
                            return new OrganizationSummary(
                                    org.getId(), org.getName(), org.getSlug(), m.getRole());
                        })
                .filter(java.util.Objects::nonNull)
                .toList();
    }
}