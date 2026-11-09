package com.workflowplatform.core.identityaccess.user.integration.port;

import java.util.UUID;

public interface UserSecurityPort {

    String hashPassword(String rawPassword);

    boolean matches(String rawPassword, String passwordHash);

    String generateTemporaryPassword();

    void invalidateAllSessions(UUID userId);
}