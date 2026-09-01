package com.workflowplatform.core.identityaccess.authentication.application.port.out;

import java.util.UUID;

public interface SsoUserProvisioningPort {
    UUID findOrCreateSsoUser(String email, String displayName);
}
