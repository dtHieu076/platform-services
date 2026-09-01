package com.workflowplatform.core.topic.application.port.out;

import java.util.Set;
import java.util.UUID;

public interface CurrentTopicActorPort {
    UUID currentActorId();
    boolean platformAdmin();
    Set<UUID> scopedTeamIds();
}
