package com.workflowplatform.core.usertask.application.port.out;

import java.util.UUID;

public interface UserTaskEnvironmentPort {
    UUID resolve(String environment);
}
