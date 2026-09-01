package com.workflowplatform.core.bpmnevent.application.port.out;

import java.time.Instant;

public interface BpmnEventTimePort {
    Instant now();
}
