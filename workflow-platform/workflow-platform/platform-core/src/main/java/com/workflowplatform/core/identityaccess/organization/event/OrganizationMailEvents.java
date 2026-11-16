package com.workflowplatform.core.identityaccess.organization.event;

public final class OrganizationMailEvents {
  private OrganizationMailEvents() {}

  public record VerificationMailRequested(String email, String displayName, String rawToken) {}

  public record InvitationMailRequested(
      String email,
      String organizationName,
      String inviterDisplayName,
      String role,
      String rawToken) {}
}
