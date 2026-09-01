package com.workflowplatform.core.identityaccess.authentication.application.port.out;

import java.util.UUID;

public interface AuthenticationRequestContextPort {
    UUID currentUserId();
    String ipAddress();
    String userAgent();
}
