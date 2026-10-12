package com.workflowplatform.core.identityaccess.user.integration.adapter;

import com.workflowplatform.core.identityaccess.user.integration.UserOwnershipGuardPort;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class UserOwnershipGuardAdapter implements UserOwnershipGuardPort {

  @Override
  public boolean ownsActiveProcessDefinition(UUID userId) {
    // Placeholder — hiện chưa có ownership guard thật.
    return false;
  }
}
