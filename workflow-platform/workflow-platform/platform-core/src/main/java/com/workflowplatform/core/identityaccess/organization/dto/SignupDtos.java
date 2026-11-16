package com.workflowplatform.core.identityaccess.organization.dto;

import java.util.UUID;

public final class SignupDtos {
  private SignupDtos() {}

  public record RegisterUserRequest(String email, String password, String displayName) {}

  public record RegisterUserResponse(UUID userId, String email, boolean requiresVerification) {}

  public record VerifyEmailRequest(String token) {}

  public record VerifyEmailResponse(
      UUID userId, String email, UUID organizationId, UUID environmentId) {}

  public record ResendVerificationRequest(String email) {}

  public record InvitationPreviewResponse(
      UUID organizationId,
      String organizationName,
      String email,
      String role,
      String inviterDisplayName,
      java.time.Instant expiresAt,
      boolean accountExists,
      boolean hasLocalPassword) {}

  public record AcceptInvitationRequest(String token, String password, String displayName) {}

  public record AcceptInvitationWithGoogleRequest(
      @jakarta.validation.constraints.NotBlank(message = "Token không được để trống") String token,
      @jakarta.validation.constraints.NotBlank(message = "Google idToken không được để trống")
          String idToken) {}

  public record AcceptInvitationResponse(
      UUID userId,
      String email,
      UUID organizationId,
      UUID organizationMemberId,
      boolean accountCreated) {}
}
