package com.workflowplatform.core.identityaccess.authentication.integration;

import java.util.UUID;

public interface SsoUserProvisioningPort {

  UUID findOrCreateSsoUser(String email, String displayName);
}
