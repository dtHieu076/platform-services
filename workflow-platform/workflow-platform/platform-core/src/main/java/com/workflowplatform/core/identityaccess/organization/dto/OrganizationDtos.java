package com.workflowplatform.core.identityaccess.organization.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class OrganizationDtos {
  private OrganizationDtos() {}

  public record OrganizationResponse(
      UUID id,
      String name,
      String slug,
      UUID ownerUserId,
      String plan,
      String status,
      Instant createdAt,
      Instant updatedAt) {}

  public record OrganizationSummaryResponse(
      UUID id, String name, String slug, String role, boolean isDefault) {}

  public record OrganizationMemberResponse(
      UUID id,
      UUID userId,
      String email,
      String displayName,
      String role,
      String status,
      Instant joinedAt,
      Instant invitedAt) {}

  public record InvitationResponse(
      UUID id,
      String email,
      String role,
      UUID invitedBy,
      Instant expiresAt,
      Instant createdAt,
      boolean expired) {}

  public record OrganizationDetailResponse(
      OrganizationResponse organization,
      List<OrganizationMemberResponse> members,
      int pendingInvitationCount) {
    public OrganizationDetailResponse {
      members = members == null ? List.of() : List.copyOf(members);
    }
  }

  public record CreateOrganizationRequest(String name, String slug) {}

  public record UpdateOrganizationRequest(String name, String slug) {}

  public record InviteMemberRequest(String email, String role) {}

  public record UpdateMemberRoleRequest(String role) {}

  public record TransferOwnershipRequest(
      @jakarta.validation.constraints.NotNull(message = "newOwnerUserId is required")
          UUID newOwnerUserId) {}
}
