package com.workflowplatform.core.identityaccess.organization.integration.adapter;

import com.workflowplatform.core.identityaccess.organization.event.OrganizationMailEvents.InvitationMailRequested;
import com.workflowplatform.core.identityaccess.organization.event.OrganizationMailEvents.VerificationMailRequested;
import com.workflowplatform.core.identityaccess.organization.integration.OrganizationPorts.OrganizationEmailPort;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class OrganizationEmailAdapter implements OrganizationEmailPort {

  private final ApplicationEventPublisher eventPublisher;

  @Override
  public void sendVerificationEmail(String email, String displayName, String rawToken) {
    eventPublisher.publishEvent(new VerificationMailRequested(email, displayName, rawToken));
  }

  @Override
  public void sendInvitationEmail(
      String email,
      String organizationName,
      String inviterDisplayName,
      String role,
      String rawToken) {
    eventPublisher.publishEvent(
        new InvitationMailRequested(email, organizationName, inviterDisplayName, role, rawToken));
  }
}
