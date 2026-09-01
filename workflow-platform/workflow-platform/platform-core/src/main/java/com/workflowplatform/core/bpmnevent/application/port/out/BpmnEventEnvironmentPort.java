package com.workflowplatform.core.bpmnevent.application.port.out;

import java.util.UUID;

public interface BpmnEventEnvironmentPort {
    UUID resolve(String environment);
}
