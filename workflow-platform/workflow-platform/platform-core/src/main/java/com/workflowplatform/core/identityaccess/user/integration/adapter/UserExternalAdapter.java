package com.workflowplatform.core.identityaccess.user.integration.adapter;

import com.workflowplatform.core.identityaccess.user.integration.port.UserExternalPort;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class UserExternalAdapter implements UserExternalPort {

    @Override
    public void sendInvitation(UUID userId, String email) {
        // TODO: gọi notification module
    }

    @Override
    public boolean ownsActiveProcessDefinition(UUID userId) {
        // TODO: lookup ownership trong workflow module
        return false;
    }
}