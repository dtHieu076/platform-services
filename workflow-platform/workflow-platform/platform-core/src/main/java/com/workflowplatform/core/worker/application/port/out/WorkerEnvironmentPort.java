package com.workflowplatform.core.worker.application.port.out;

import java.util.UUID;

public interface WorkerEnvironmentPort {
    UUID resolve(String environment);
}
