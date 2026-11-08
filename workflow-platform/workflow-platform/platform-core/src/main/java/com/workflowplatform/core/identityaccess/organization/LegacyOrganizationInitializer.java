package com.workflowplatform.core.identityaccess.organization;

import com.workflowplatform.core.identityaccess.organization.entity.OrganizationEntity;
import com.workflowplatform.core.identityaccess.organization.entity.OrganizationMemberEntity;
import com.workflowplatform.core.identityaccess.organization.repository.OrganizationMemberRepository;
import com.workflowplatform.core.identityaccess.organization.repository.OrganizationRepository;
import com.workflowplatform.core.identityaccess.user.entity.UserEntity;
import com.workflowplatform.core.identityaccess.user.repository.UserRepository;
import com.workflowplatform.core.identityaccess.user.repository.UserRoleRepository;
import com.workflowplatform.core.shared.port.ClockPort;
import com.workflowplatform.core.systemconfig.entity.EnvironmentEntity;
import com.workflowplatform.core.systemconfig.repository.EnvironmentRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@Order(2)
@RequiredArgsConstructor
public class LegacyOrganizationInitializer implements ApplicationRunner {

  private static final String INTERNAL_SLUG = "internal";

  private final OrganizationRepository organizations;
  private final OrganizationMemberRepository members;
  private final UserRepository users;
  private final UserRoleRepository userRoles;
  private final EnvironmentRepository environments;
  private final ClockPort clock;

  @Override
  @Transactional
  public void run(ApplicationArguments args) {
    if (organizations.countByDeletedAtIsNull() > 0) return;
    List<UserEntity> allUsers = users.findAll();
    if (allUsers.isEmpty()) return;

    Optional<UUID> ownerCandidate =
        allUsers.stream()
            .filter(u -> userRoles.hasRole(u.getId(), "platform_admin"))
            .map(UserEntity::getId)
            .findFirst();

    UUID ownerId = ownerCandidate.orElseGet(() -> allUsers.get(0).getId());

    Instant now = clock.now();
    OrganizationEntity org =
        OrganizationEntity.create(
            "Internal",
            INTERNAL_SLUG,
            ownerId,
            OrganizationEntity.PLAN_ENTERPRISE);
    org = organizations.save(org);

    EnvironmentEntity defaultEnv = resolveOrCreateDefaultEnv(org.getId(), now);

    for (UserEntity user : allUsers) {
      boolean isAdmin = userRoles.hasRole(user.getId(), "platform_admin");
      OrganizationMemberEntity m =
          OrganizationMemberEntity.createActive(
              org.getId(),
              user.getId(),
              isAdmin
                  ? OrganizationMemberEntity.ROLE_OWNER
                  : OrganizationMemberEntity.ROLE_MEMBER,
              now);
      members.save(m);
      user.setDefaultOrganizationId(org.getId());
      users.save(user);
    }

    log.info(
        "legacy_organization_initialized orgId={} owner={} users={} envId={}",
        org.getId(),
        ownerId,
        allUsers.size(),
        defaultEnv == null ? null : defaultEnv.getId());
  }

  private EnvironmentEntity resolveOrCreateDefaultEnv(UUID orgId, Instant now) {
    List<EnvironmentEntity> existing = environments.findAll();
    if (!existing.isEmpty()) {
      EnvironmentEntity first = existing.get(0);
      if (first.getOrganizationId() == null) {
        first.setOrganizationId(orgId);
        first.setDefault(true);
        return environments.save(first);
      }
      return first;
    }
    EnvironmentEntity env =
        EnvironmentEntity.create(
            INTERNAL_SLUG + "-default",
            "Default",
            "Auto-provisioned environment for internal workspace",
            false);
    env.setOrganizationId(orgId);
    env.setDefault(true);
    return environments.save(env);
  }
}