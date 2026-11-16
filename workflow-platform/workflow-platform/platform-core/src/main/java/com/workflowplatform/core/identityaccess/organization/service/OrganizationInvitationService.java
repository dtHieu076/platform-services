package com.workflowplatform.core.identityaccess.organization.service;

import com.workflowplatform.core.identityaccess.organization.dto.OrganizationDtos.InvitationResponse;
import com.workflowplatform.core.identityaccess.organization.dto.OrganizationDtos.InviteMemberRequest;
import com.workflowplatform.core.identityaccess.organization.dto.SignupDtos.AcceptInvitationRequest;
import com.workflowplatform.core.identityaccess.organization.dto.SignupDtos.AcceptInvitationResponse;
import com.workflowplatform.core.identityaccess.organization.dto.SignupDtos.InvitationPreviewResponse;
import java.util.List;
import java.util.UUID;

public interface OrganizationInvitationService {

  InvitationResponse invite(UUID actorUserId, UUID organizationId, InviteMemberRequest request);

  List<InvitationResponse> listPending(UUID actorUserId, UUID organizationId);

  void resend(UUID actorUserId, UUID organizationId, UUID invitationId);

  void revoke(UUID actorUserId, UUID organizationId, UUID invitationId);

  InvitationPreviewResponse preview(String rawToken);

  AcceptInvitationResponse accept(AcceptInvitationRequest request);

  AcceptInvitationResponse acceptForVerifiedEmail(
      String rawToken, String verifiedEmail, String displayName);
}
