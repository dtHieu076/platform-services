package com.workflowplatform.core.identityaccess.organization.repository;

import com.workflowplatform.core.identityaccess.organization.entity.OrganizationMemberEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrganizationMemberRepository
    extends JpaRepository<OrganizationMemberEntity, UUID> {

  List<OrganizationMemberEntity> findByOrganizationIdAndStatus(
      UUID organizationId, String status);

  List<OrganizationMemberEntity> findByUserIdAndStatus(UUID userId, String status);

  Optional<OrganizationMemberEntity> findByOrganizationIdAndUserId(
      UUID organizationId, UUID userId);

  boolean existsByOrganizationIdAndUserIdAndStatus(
      UUID organizationId, UUID userId, String status);

  @Query(
      "SELECT COUNT(m) FROM OrganizationMemberEntity m "
          + "WHERE m.organizationId = :orgId AND m.role = 'owner' AND m.status = 'active'")
  long countActiveOwners(@Param("orgId") UUID organizationId);

  @Query(
      "SELECT COUNT(m) FROM OrganizationMemberEntity m "
          + "WHERE m.organizationId = :orgId "
          + "AND m.role = 'owner' AND m.status = 'active' AND m.userId <> :excludeUserId")
  long countOtherActiveOwners(
      @Param("orgId") UUID organizationId, @Param("excludeUserId") UUID excludeUserId);
}