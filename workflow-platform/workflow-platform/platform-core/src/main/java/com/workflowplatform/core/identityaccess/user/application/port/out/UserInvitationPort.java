package com.workflowplatform.core.identityaccess.user.application.port.out;

import java.util.UUID;

public interface UserInvitationPort {
    void sendInvitation(UUID userId, String email);
}
