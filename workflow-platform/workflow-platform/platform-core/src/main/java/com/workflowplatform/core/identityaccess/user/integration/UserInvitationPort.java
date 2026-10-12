package com.workflowplatform.core.identityaccess.user.integration;

import java.util.UUID;

public interface UserInvitationPort {
  void sendInvitation(UUID userId, String email);
}
