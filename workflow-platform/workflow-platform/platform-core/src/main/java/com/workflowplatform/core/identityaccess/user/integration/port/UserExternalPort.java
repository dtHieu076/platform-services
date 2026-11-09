package com.workflowplatform.core.identityaccess.user.integration.port;

import java.util.UUID;

public interface UserExternalPort {

    void sendInvitation(UUID userId, String email);

    boolean ownsActiveProcessDefinition(UUID userId);
}