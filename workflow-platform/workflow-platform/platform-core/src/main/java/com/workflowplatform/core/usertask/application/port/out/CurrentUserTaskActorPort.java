package com.workflowplatform.core.usertask.application.port.out;

import java.util.Set;
import java.util.UUID;

public interface CurrentUserTaskActorPort {
    UUID currentActorId();
    String currentActorName();
    boolean platformAdmin();
    Set<UUID> scopedTeamIds();
}
