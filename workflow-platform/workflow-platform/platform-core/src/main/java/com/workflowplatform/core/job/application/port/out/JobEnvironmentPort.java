package com.workflowplatform.core.job.application.port.out;

import java.util.UUID;

public interface JobEnvironmentPort {
    UUID resolve(String environment);
}
