package com.workflowplatform.core.identityaccess.organization.service.impl;

import com.workflowplatform.core.identityaccess.organization.entity.OrganizationEntity;
import com.workflowplatform.core.identityaccess.organization.entity.OrganizationMemberEntity;
import com.workflowplatform.core.identityaccess.organization.integration.OrganizationPorts.OrganizationUserWriterPort;
import com.workflowplatform.core.identityaccess.organization.policy.OrganizationPolicies.SlugPolicy;
import com.workflowplatform.core.identityaccess.organization.repository.OrganizationMemberRepository;
import com.workflowplatform.core.identityaccess.organization.repository.OrganizationRepository;
import com.workflowplatform.core.identityaccess.organization.service.OrganizationProvisioningService;
import com.workflowplatform.core.shared.port.ClockPort;
import com.workflowplatform.core.systemconfig.entity.EnvironmentEntity;
import com.workflowplatform.core.systemconfig.repository.EnvironmentRepository;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class OrganizationProvisioningServiceImpl implements OrganizationProvisioningService {

  private static final int MAX_SLUG_RETRIES = 20;

  private final OrganizationRepository organizations;
  private final OrganizationMemberRepository members;
  private final EnvironmentRepository environments;
  private final OrganizationUserWriterPort userWriter;
  private final SlugPolicy slugPolicy;
  private final ClockPort clock;

  @Override
  public ProvisionedOrganization provisionPersonalOrganization(
      UUID userId, String email, String displayName) {
    Instant now = clock.now();
    String baseSlug = slugPolicy.slugify(deriveOrgName(email, displayName));
    String uniqueSlug = resolveUniqueSlug(baseSlug);

    OrganizationEntity org =
        OrganizationEntity.create(
            deriveOrgName(email, displayName), uniqueSlug, userId, OrganizationEntity.PLAN_FREE);
    org = organizations.save(org);

    OrganizationMemberEntity owner =
        OrganizationMemberEntity.createActive(
            org.getId(), userId, OrganizationMemberEntity.ROLE_OWNER, now);
    members.save(owner);

    EnvironmentEntity env =
        EnvironmentEntity.create(
            uniqueSlug + "-default",
            "Default",
            "Auto-provisioned environment for personal workspace",
            false);
    env.setOrganizationId(org.getId());
    env.setDefault(true);
    env = environments.save(env);

    userWriter.setDefaultOrganization(userId, org.getId());

    return new ProvisionedOrganization(org.getId(), env.getId());
  }

  private String resolveUniqueSlug(String baseSlug) {
    if (!organizations.existsBySlugIgnoreCaseAndDeletedAtIsNull(baseSlug)) {
      return baseSlug;
    }
    for (int i = 0; i < MAX_SLUG_RETRIES; i++) {
      String candidate = truncateSlug(baseSlug + "-" + shortSuffix());
      if (!organizations.existsBySlugIgnoreCaseAndDeletedAtIsNull(candidate)) {
        return candidate;
      }
    }
    throw new IllegalStateException("ORG_SLUG_GENERATION_EXHAUSTED");
  }

  private static String truncateSlug(String value) {
    return value.length() > 64 ? value.substring(0, 64) : value;
  }

  private static String shortSuffix() {
    return UUID.randomUUID().toString().substring(0, 6);
  }

  private static String deriveOrgName(String email, String displayName) {
    if (displayName != null && !displayName.isBlank()) {
      return displayName.trim();
    }
    int at = email == null ? -1 : email.indexOf('@');
    String local = at > 0 ? email.substring(0, at) : (email == null ? "workspace" : email);
    return local.isBlank() ? "workspace" : local;
  }
}