package com.workflowplatform.core.integration.application.port.out;
import java.util.UUID;
public interface CurrentActorPort {
    UUID currentActorId();
    boolean platformAdmin();
}
