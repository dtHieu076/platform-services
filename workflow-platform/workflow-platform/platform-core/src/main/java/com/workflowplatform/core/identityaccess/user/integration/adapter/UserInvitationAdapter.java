package com.workflowplatform.core.identityaccess.user.integration.adapter;

import com.workflowplatform.core.identityaccess.user.integration.UserInvitationPort;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class UserInvitationAdapter implements UserInvitationPort {

  @Override
  public void sendInvitation(UUID userId, String email) {
    // Placeholder — wire with notification module khi có yêu cầu.
  }
}
