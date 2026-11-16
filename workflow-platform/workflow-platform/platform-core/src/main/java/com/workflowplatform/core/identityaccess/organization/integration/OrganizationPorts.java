package com.workflowplatform.core.identityaccess.organization.integration;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public final class OrganizationPorts {
  private OrganizationPorts() {}

  public interface OrganizationAuditPort {
    void recordOrganizationCreated(UUID actorId, UUID organizationId, String slug);

    void recordOrganizationUpdated(UUID actorId, UUID organizationId, String slug);

    void recordOrganizationDeleted(UUID actorId, UUID organizationId, String slug);

    void recordMemberInvited(UUID actorId, UUID organizationId, String invitedEmail, String role);

    void recordMemberJoined(UUID userId, UUID organizationId, String role);

    void recordMemberRoleChanged(
        UUID actorId, UUID organizationId, UUID userId, String oldRole, String newRole);

    void recordMemberRemoved(UUID actorId, UUID organizationId, UUID userId);
  }

  public interface OrganizationEmailPort {
    void sendVerificationEmail(String email, String displayName, String rawToken);

    void sendInvitationEmail(
        String email,
        String organizationName,
        String inviterDisplayName,
        String role,
        String rawToken);
  }

  public interface OrganizationUserWriterPort {
    UUID createPendingUser(String email, String displayName, String rawPassword);

    UUID createSsoUser(String email, String displayName);

    void markEmailVerified(UUID userId);

    void setDefaultOrganization(UUID userId, UUID organizationId);

    Optional<UUID> findDefaultOrganizationId(UUID userId);

    void reassignDefaultOrganizationOnDelete(
        UUID deletedOrganizationId, java.util.List<UUID> affectedUserIds);

    Optional<UserSnapshot> findByEmail(String email);

    Optional<UserSnapshot> findById(UUID userId);

    boolean existsByEmail(String email);

    record UserSnapshot(
        UUID id,
        String email,
        String displayName,
        String status,
        Instant deletedAt,
        Instant emailVerifiedAt,
        boolean hasLocalPassword) {
      public boolean isVerified() {
        return emailVerifiedAt != null;
      }

      public boolean isDisabled() {
        return deletedAt != null || "disabled".equalsIgnoreCase(status);
      }
    }
  }
}
