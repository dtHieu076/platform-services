package com.workflowplatform.core.systemconfig.application.port.out;

import java.util.UUID;

public interface CurrentActorPort {
    UUID requireActorId();
}
