package com.workflowplatform.core.identityaccess.authentication.infrastructure.request;

import com.workflowplatform.core.identityaccess.authentication.application.port.out.AuthenticationRequestContextPort;
import java.util.UUID;

public final class AuthenticationRequestContextAdapter implements AuthenticationRequestContextPort { public UUID currentUserId() { return new UUID(0L,0L); } public String ipAddress() { return ""; } public String userAgent() { return ""; } }
