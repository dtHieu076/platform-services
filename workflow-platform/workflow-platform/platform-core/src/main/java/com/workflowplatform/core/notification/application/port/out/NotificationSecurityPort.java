package com.workflowplatform.core.notification.application.port.out;

import java.util.UUID;

public interface NotificationSecurityPort {
    UUID currentActorId();
    void assertTeamScope(UUID ownerTeamId);
}
