package com.workflowplatform.core.identityaccess.organization.repository;

import com.workflowplatform.core.identityaccess.organization.entity.OrganizationInvitationEntity;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrganizationInvitationRepository
    extends JpaRepository<OrganizationInvitationEntity, UUID> {
  Optional<OrganizationInvitationEntity> findByTokenHash(String tokenHash);

  @Query(
      "SELECT i FROM OrganizationInvitationEntity i "
          + "WHERE i.organizationId = :orgId "
          + "AND i.acceptedAt IS NULL AND i.revokedAt IS NULL "
          + "ORDER BY i.createdAt DESC")
  List<OrganizationInvitationEntity> findPendingByOrganization(@Param("orgId") UUID orgId);

  @Query(
      "SELECT COUNT(i) > 0 FROM OrganizationInvitationEntity i "
          + "WHERE i.organizationId = :orgId AND LOWER(i.email) = LOWER(:email) "
          + "AND i.acceptedAt IS NULL AND i.revokedAt IS NULL "
          + "AND i.expiresAt > :now")
  boolean existsPending(
      @Param("orgId") UUID orgId, @Param("email") String email, @Param("now") Instant now);

  @org.springframework.data.jpa.repository.Modifying(
      flushAutomatically = true,
      clearAutomatically = true)
  @Query(
      "UPDATE OrganizationInvitationEntity i SET i.revokedAt = :now "
          + "WHERE i.organizationId = :orgId AND LOWER(i.email) = LOWER(:email) "
          + "AND i.acceptedAt IS NULL AND i.revokedAt IS NULL AND i.expiresAt <= :now")
  int revokeExpiredPending(
      @Param("orgId") UUID orgId, @Param("email") String email, @Param("now") Instant now);
}
