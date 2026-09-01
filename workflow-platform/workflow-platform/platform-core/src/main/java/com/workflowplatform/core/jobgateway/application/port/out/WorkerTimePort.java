package com.workflowplatform.core.jobgateway.application.port.out;

import java.time.Instant;

public interface WorkerTimePort {
    Instant now();
}
