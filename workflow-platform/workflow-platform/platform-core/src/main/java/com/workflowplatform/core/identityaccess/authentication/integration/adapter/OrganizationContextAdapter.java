package com.workflowplatform.core.identityaccess.authentication.integration.adapter;

import com.workflowplatform.core.identityaccess.authentication.integration.port.OrganizationContextPort;
import com.workflowplatform.core.identityaccess.organization.entity.OrganizationEntity;
import com.workflowplatform.core.identityaccess.organization.entity.OrganizationMemberEntity;
import com.workflowplatform.core.identityaccess.organization.repository.OrganizationMemberRepository;
import com.workflowplatform.core.identityaccess.organization.repository.OrganizationRepository;
import com.workflowplatform.core.systemconfig.repository.EnvironmentRepository;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class OrganizationContextAdapter implements OrganizationContextPort {

  private final OrganizationMemberRepository members;
  private final OrganizationRepository organizations;
  private final EnvironmentRepository environments;

  @Override
  public Optional<UUID> findFirstActiveOrganizationId(UUID userId) {
    if (userId == null) {
      return Optional.empty();
    }
    List<UUID> memberOrgIds =
        members.findByUserIdAndStatus(userId, OrganizationMemberEntity.STATUS_ACTIVE).stream()
            .map(OrganizationMemberEntity::getOrganizationId)
            .toList();
    if (memberOrgIds.isEmpty()) {
      return Optional.empty();
    }
    var activeIds =
        organizations.findAllByIdInAndDeletedAtIsNull(memberOrgIds).stream()
            .map(OrganizationEntity::getId)
            .collect(Collectors.toSet());
    return memberOrgIds.stream().filter(activeIds::contains).findFirst();
  }

  @Override
  public boolean isActiveMember(UUID userId, UUID organizationId) {
    if (userId == null || organizationId == null) {
      return false;
    }
    return organizations.findByIdAndDeletedAtIsNull(organizationId).isPresent()
        && members.existsByOrganizationIdAndUserIdAndStatus(
            organizationId, userId, OrganizationMemberEntity.STATUS_ACTIVE);
  }

  @Override
  public List<OrganizationSummary> listActiveOrganizations(UUID userId) {
    if (userId == null) {
      return List.of();
    }
    List<OrganizationMemberEntity> memberships =
        members.findByUserIdAndStatus(userId, OrganizationMemberEntity.STATUS_ACTIVE);
    if (memberships.isEmpty()) {
      return List.of();
    }

    List<UUID> orgIds =
        memberships.stream().map(OrganizationMemberEntity::getOrganizationId).toList();
    Map<UUID, OrganizationEntity> orgById =
        organizations.findAllByIdInAndDeletedAtIsNull(orgIds).stream()
            .collect(Collectors.toMap(OrganizationEntity::getId, Function.identity()));

    return memberships.stream()
        .map(m -> {
          OrganizationEntity org = orgById.get(m.getOrganizationId());
          if (org == null) {
            return null;
          }
          return new OrganizationSummary(org.getId(), org.getName(), org.getSlug(), m.getRole());
        })
        .filter(Objects::nonNull)
        .toList();
  }

  @Override
  public Optional<EnvironmentSummary> findDefaultForOrganization(UUID organizationId) {
    if (organizationId == null) {
      return Optional.empty();
    }
    return environments.findAllByOrganizationIdOrderByDefaultThenCreated(organizationId).stream()
        .findFirst()
        .map(e -> new EnvironmentSummary(e.getId(), e.getName()));
  }
}
