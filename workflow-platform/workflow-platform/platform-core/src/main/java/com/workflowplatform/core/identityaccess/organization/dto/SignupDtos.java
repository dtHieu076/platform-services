package com.workflowplatform.core.identityaccess.organization.dto;

import java.util.UUID;

public final class SignupDtos {
  private SignupDtos() {}

  public record RegisterUserRequest(String email, String password, String displayName) {}

  public record RegisterUserResponse(
      UUID userId, String email, boolean requiresVerification) {}

  public record VerifyEmailRequest(String token) {}

  public record VerifyEmailResponse(
      UUID userId, String email, UUID organizationId, UUID environmentId) {}

  public record ResendVerificationRequest(String email) {}

  public record AcceptInvitationRequest(String token, String password, String displayName) {}

  public record AcceptInvitationResponse(
      UUID userId,
      String email,
      UUID organizationId,
      UUID organizationMemberId,
      boolean accountCreated) {}
}